-- Run as MySQL administrator (e.g. in Workbench).
CREATE DATABASE IF NOT EXISTS smartspend CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- Create a dedicated local user in Workbench and grant it privileges on smartspend.*.
-- Or uncomment and replace the placeholder password:
-- CREATE USER 'smartspend_user'@'localhost' IDENTIFIED BY 'REPLACE_WITH_YOUR_PASSWORD';
-- GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX ON smartspend.* TO 'smartspend_user'@'localhost';
USE smartspend;
-- The Java program creates the two tables at startup.
