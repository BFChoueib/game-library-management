# Testing

The project includes automated JUnit 5 tests and a manual checklist for console flows.

## 1. Running the automated tests

From the repository root:

```bash
mvn test
```

Expected summary:

```text
Tests run: 10, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

Run one test class:

```bash
mvn -Dtest=DatabaseManagerTest test
mvn -Dtest=GameLibraryServiceTest test
```

Run one test method:

```bash
mvn -Dtest=GameLibraryServiceTest#installingAndUninstallingCreatesAndRemovesLocalGameFiles test
```

The build was verified locally with JDK 21.0.8 compiling to Java 17 and Apache Maven 3.10.0.

## 2. Test isolation

The tests never use the application's default `game_library.db` or `game_installations/` folder.

- Each test receives a fresh JUnit `@TempDir`.
- `DatabaseManager.DB_PATH_PROPERTY` (`gamelibrary.db`) points to a temporary SQLite file.
- `GameFileManager.INSTALLATIONS_PROPERTY` (`gamelibrary.installations`) points to a temporary installation folder.
- System properties are restored after each test.
- `DatabaseManager.initializeDatabase()` creates the schema and seed data inside the temporary database.

## 3. Automated test coverage

### `database.DatabaseManagerTest`

| Test | What it verifies |
|---|---|
| `initializeDatabaseSeedsExpectedRows` | A fresh database contains 2 users, 5 games, 2 library rows, and 2 transactions |
| `initializeDatabaseIsIdempotent` | Calling initialization repeatedly does not duplicate users, games, library rows, or transactions |
| `deletingUserCascadesToLibraryAndTransactions` | Deleting `john` also removes his library rows and transactions while leaving the catalog intact |
| `libraryRejectsDuplicateOwnership` | A direct duplicate `(user_id, game_id)` insert violates the unique constraint |

### `service.GameLibraryServiceTest`

| Test | What it verifies |
|---|---|
| `registeredUsersCanLogInAndRolesAreDistinguished` | Seeded admin and user accounts log in, a newly registered user can log in, roles are detected correctly, and a wrong password is rejected |
| `adminCanAddAndDeleteGames` | Adding a unique game increases the catalog size; deleting it removes it |
| `purchasedGameAppearsOnceInLibraryAndInTransactionHistory` | Repeated library inserts create one owned copy, the game appears in the library, and the transaction is stored with the correct amount and a recent timestamp |
| `generatedTransactionIdsAreUniqueAndFitTheColumn` | 200 generated IDs are unique, match `T` plus 12 hexadecimal characters, and fit the `VARCHAR(20)` column |
| `profileEmailAndPasswordUpdatesArePersisted` | `updateUser` saves email and password to SQLite, and authentication accepts only the new password |
| `installingAndUninstallingCreatesAndRemovesLocalGameFiles` | Install creates the folder, placeholder files, and 1–5 save files, and marks the library row installed; uninstall deletes the folder, clears the install path, and marks the row not installed |

These tests cover the core service and database behaviour. The set includes regression checks for previously observed issues:

- Duplicate demo library rows after repeated startups (covered by `initializeDatabaseIsIdempotent`).
- SQLite locking during uninstall when a read result set stayed open while another connection updated the row (covered by the install/uninstall test).
- Transaction timestamp mismatch when reading SQLite UTC timestamps (covered by the recent-timestamp assertion).
- Transaction ID collisions after restarting the application (covered by the unique ID test).

## 4. Manual test checklist

Console paths are also checked manually because the current automated tests call services directly rather than feeding input through `Scanner`.

| ID | Scenario | Steps | Expected result |
|---|---|---|---|
| M01 | First run creates storage | Start the JAR in an empty directory | `game_library.db` is created, initialization succeeds, and the main menu appears |
| M02 | Invalid login | Choose `1` and enter an unknown username or wrong password | `Invalid username or password!` is printed and the main menu returns |
| M03 | Duplicate registration | Choose `2` and use an existing username such as `john` | `Username already exists!` is printed and no new user is created |
| M04 | Admin adds a duplicate game | Log in as `admin`, choose `1`, and enter an existing game ID | `Game ID already exists!` is printed and the catalog is unchanged |
| M05 | Non-numeric menu or price input | Enter text where a number is expected | The prompt repeats until a valid number is entered |
| M06 | Duplicate purchase through the menu | Log in as `john`, choose `3`, and enter `G002` | `You already own this game!` is printed |
| M07 | Install without owning | Log in as a new user, choose `4`, and enter a game ID from the full catalog that is not in the library | `You don't own this game! Purchase it first.` is printed |
| M08 | Install and view files | As `john`, choose `3` for `G003`, then `4` for `G003` and answer `y`; open `game_installations/john/Stardew_Valley/` | Placeholder `.exe`, `README.txt`, `config.ini`, and 1–5 save files exist; option `6` lists the game |
| M09 | Cancel install | Choose `4` for an owned, not-installed game and answer `n` | `Download cancelled.` is printed and no files or state changes are created |
| M10 | Install twice | Try to install a game that is already installed | `Game is already installed!` and the existing path are printed |
| M11 | Uninstall cancel and confirm | Choose `5` for an installed game, answer `n`, then repeat and answer `y` | Cancel leaves files and state unchanged; confirm deletes the folder and clears installed state |
| M12 | Profile update survives restart | Choose `8`, change email or password, log out, exit, restart, and log in with the new values | New values persist after restart; old password no longer works if changed |
| M13 | Transaction history order and time | Buy two games and open option `9` | Both transactions appear, newest first, with amounts and local times consistent with purchase confirmations |
| M14 | Admin deletes a user | As `admin`, choose `5` and delete a user other than `admin` | The user and related library/transaction rows are removed; local install folders remain on disk |
| M15 | Reset demo data | Stop the app, delete `game_library.db`, and restart | Seed accounts, catalog, library entries, and transactions are recreated; installed state resets |

A scripted smoke session against the packaged JAR covered the main admin path, registration, login, game purchase, duplicate purchase rejection, install, installed-game listing, account summary, profile update, transaction history, uninstall, and exit.

## 5. Known gaps

The automated suite does not currently cover:

- End-to-end console input via `Scanner` (menus and prompts are checked manually).
- Password hashing or security hardening, which are outside the current coursework scope.
- Concurrent access from multiple application instances.
- Cleanup of local installation folders when an administrator deletes a user or a game.
- Input validation for blank or malformed emails and weak passwords.

These items are documented as limitations or future improvements in the main [README](../README.md#limitations-and-notes).
