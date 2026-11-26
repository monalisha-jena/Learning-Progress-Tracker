-- Optional one-time setup. The app also creates the database automatically
-- (createDatabaseIfNotExist=true), then Hibernate creates the tables
-- (accounts, learners, activities, assignments) and DataSeeder inserts the demo data.

CREATE DATABASE IF NOT EXISTS learning_tracker CHARACTER SET utf8mb4;

-- Optional dedicated user (choose your own password, never commit it):
-- CREATE USER 'tracker_user'@'localhost' IDENTIFIED BY 'change_me';
-- GRANT ALL PRIVILEGES ON learning_tracker.* TO 'tracker_user'@'localhost';