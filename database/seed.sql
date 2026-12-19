-- Game Library Management System - demo seed data
-- The application inserts this data automatically with INSERT OR IGNORE.
-- Demo credentials are for local coursework only; do not reuse them in production.
-- Manual setup:
--   sqlite3 game_library.db < database/schema.sql
--   sqlite3 game_library.db < database/seed.sql

-- Demo accounts:
--   admin / admin123   (ADMIN)
--   john  / password123 (USER)
INSERT OR IGNORE INTO users (username, password, email, user_type)
VALUES ('admin', 'admin123', 'admin@gamelibrary.com', 'ADMIN');

INSERT OR IGNORE INTO users (username, password, email)
VALUES ('john', 'password123', 'john@email.com');

-- Demo catalog
INSERT OR IGNORE INTO games (game_id, title, genre, price, description) VALUES
    ('G001', 'The Witcher 3', 'RPG', 29.99, 'Open world RPG adventure'),
    ('G002', 'Counter Strike 2', 'FPS', 0.00, 'Competitive shooter'),
    ('G003', 'Stardew Valley', 'Simulation', 14.99, 'Farming simulator'),
    ('G004', 'Minecraft', 'Sandbox', 26.95, 'Creative building game'),
    ('G005', 'Grand Theft Auto V', 'Action', 29.99, 'Open world action');

-- Demo library for john: two owned games. Installation state starts at 0 and
-- changes when the user installs or uninstalls a game through the application.
INSERT OR IGNORE INTO libraries (user_id, game_id)
SELECT u.id, 'G002' FROM users u WHERE u.username = 'john';

INSERT OR IGNORE INTO libraries (user_id, game_id)
SELECT u.id, 'G004' FROM users u WHERE u.username = 'john';

-- Demo transactions matching john's two library entries.
INSERT OR IGNORE INTO transactions (transaction_id, user_id, game_id, amount)
SELECT 'T001', u.id, 'G002', 0.00 FROM users u WHERE u.username = 'john';

INSERT OR IGNORE INTO transactions (transaction_id, user_id, game_id, amount)
SELECT 'T002', u.id, 'G004', 26.95 FROM users u WHERE u.username = 'john';
