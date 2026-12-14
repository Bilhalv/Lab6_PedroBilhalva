-- Week 13 Lab 6 - Lotto database setup
-- Run this script as an administrator (root) in MySQL Workbench or MariaDB.
--
-- MariaDB and MySQL are both supported. The Java project uses the MariaDB JDBC
-- driver because the machine has MariaDB installed, but the SQL is the same.

CREATE DATABASE IF NOT EXISTS lotto_db;
USE lotto_db;

CREATE TABLE IF NOT EXISTS lotto_results (
    run_id            INT AUTO_INCREMENT PRIMARY KEY,
    minimum_number    INT NOT NULL,
    maximum_number    INT NOT NULL,
    quantity          INT NOT NULL,
    generated_numbers VARCHAR(500) NOT NULL,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Dedicated account for the Java application. Do not use root in the app.
CREATE USER IF NOT EXISTS 'lotto_user'@'localhost' IDENTIFIED BY 'LottoPass123!';
CREATE USER IF NOT EXISTS 'lotto_user'@'127.0.0.1' IDENTIFIED BY 'LottoPass123!';

-- Keep the password in sync if the account already existed.
ALTER USER 'lotto_user'@'localhost' IDENTIFIED BY 'LottoPass123!';
ALTER USER 'lotto_user'@'127.0.0.1' IDENTIFIED BY 'LottoPass123!';

GRANT ALL PRIVILEGES ON lotto_db.* TO 'lotto_user'@'localhost';
GRANT ALL PRIVILEGES ON lotto_db.* TO 'lotto_user'@'127.0.0.1';
FLUSH PRIVILEGES;

-- Optional: confirm the table exists and is empty.
SELECT * FROM lotto_results;
