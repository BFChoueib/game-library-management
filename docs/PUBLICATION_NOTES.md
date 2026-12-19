# Publication notes

This document records how the original university archive was prepared for this repository and what changed in the code. The original archive and presentation were left untouched.

## 1. Source archive

The original `Project.rar` contained:

- An Eclipse project (`Project/`) with Java source files, compiled classes, an Eclipse classpath, a demo SQLite database, and a sample `game_installations/` folder.
- A second nested copy of the same project under `Project/Project/`.

Only the top-level project was used as the source of truth. The nested duplicate, compiled classes, local database, and generated installation files were excluded from the repository.

## 2. Packaging changes

| Area | Original | This repository |
|---|---|---|
| Build | Manual Eclipse project; `.classpath` pointed to a local JDBC JAR | Maven project (`pom.xml`) with `sqlite-jdbc` 3.51.1.0 as a managed dependency |
| Java target | Eclipse settings used JavaSE-21; presentation mentioned Java 17 | Maven compiles with `--release 17`; tested with JDK 21 |
| Source layout | `src/` directly under the Eclipse project | Standard `src/main/java` and `src/test/java` layout |
| Run command | Run from an IDE | `mvn clean package` then `java -jar target/game-library-management-1.0.0.jar` |
| Database artifacts | Demo `game_library.db` and sample install folder were stored beside the source | Generated at runtime and excluded with `.gitignore` |
| Tests | No automated tests in the archive | 10 JUnit 5 tests using temporary databases and install folders |
| Documentation | 21-slide PowerPoint presentation | Detailed README, architecture, database, user guide, testing guide, and original presentation |

The original presentation is included unchanged at [`docs/Game_Library_Management_Presentation.pptx`](Game_Library_Management_Presentation.pptx). It is kept as a historical course artifact. Where the slides and the current code differ, the README documents the behaviour implemented in the code. For example:

- The administrator menu manages games and users, but it does not display all transactions.
- Polymorphism is present through `User`/`Admin` runtime typing and `toString()` overrides, rather than through overridden service methods.

## 3. Code changes for correctness and portability

The console menus, commands, and core feature set are preserved. The following changes were made so the published version runs reliably:

### Database setup (`DatabaseManager`, `UserService`, `GameService`)

- Added `UNIQUE (user_id, game_id)` to `libraries` so a user cannot own the same game twice and repeated seed runs cannot create duplicate library rows.
- Added `ON DELETE CASCADE` to library and transaction foreign keys and enabled `PRAGMA foreign_keys = ON` on every SQLite connection. Deleting a user or game no longer leaves orphaned rows.
- Changed library inserts to `INSERT OR IGNORE`, including the purchase path.
- Made database path configurable with `-Dgamelibrary.db=<path>` for testing and local demos.
- Made schema/seed errors surface during initialization instead of being silently printed and ignored.

### Transactions (`Transaction`, `UserService`, `GameLibraryManagement`)

- Replaced the in-memory `transactionCounter`, which restarted at `T1` on every launch, with `Transaction.generateId()` using a `T` prefix and 12 uppercase hexadecimal characters. New purchases no longer collide with existing transaction IDs after a restart.
- Added a constructor that accepts the stored transaction timestamp. Transaction history now shows the original purchase time rather than the time the history was loaded.
- Interpreted SQLite `CURRENT_TIMESTAMP` values as UTC when reading history so displayed local times match the purchase confirmation.

### Profile updates (`UserService`, `GameLibraryManagement`)

- Added `UserService.updateUser(User)` to persist email and password changes.
- `modifyUserInfo()` now calls this method and reports success only when the database update succeeds. Previously the console printed success after changing only the in-memory `User` object, so changes were lost on restart.

### Simulated installation (`GameFileManager`)

- Fixed `SQLITE_BUSY` during uninstall by closing the read result set and its connection before deleting files and opening the update connection.
- Made the installation status update return a boolean so install and uninstall can report database failures accurately.
- Made the installation root configurable with `-Dgamelibrary.installations=<path>` for testing and demos.
- Replaced Unicode check/cross console symbols with `[OK]` and `[ERROR]` markers for consistent output in Windows terminals.

### Documentation and repository files

- Added `README.md`, `docs/ARCHITECTURE.md`, `docs/DATABASE.md`, `docs/USER_GUIDE.md`, `docs/TESTING.md`, and this file.
- Added `database/schema.sql` and `database/seed.sql` as SQL references mirroring the programmatic setup.
- Added `.gitignore` for Maven output, local databases, simulated installations, and IDE files.
- Added an MIT `LICENSE` file.
- Added JUnit 5 tests that use temporary directories and system-property overrides so local demo data is never touched.

## 4. Verification performed before publication

- `mvn test`: 10 tests passed, 0 failures, 0 errors.
- `mvn -DskipTests package`: produced the runnable shaded JAR.
- A scripted interactive session against the packaged JAR covered login, admin catalog and user listing, registration, purchase, duplicate purchase rejection, install, installed-game listing, account summary, profile update, transaction history, uninstall, and exit.
- Both automated and scripted runs confirmed that installed files are written under `game_installations/<username>/<Game_Title>/` and removed on uninstall.
