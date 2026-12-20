-- Optional manual initialization script for local MySQL 8.0
-- Note: JDBC URL also includes createDatabaseIfNotExist=true

CREATE DATABASE IF NOT EXISTS nqt_master
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE nqt_master;
