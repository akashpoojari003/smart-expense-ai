-- Creates one database per service (database-per-service pattern).
-- Postgres doesn't support "CREATE DATABASE IF NOT EXISTS", but this script only
-- runs once, on first container startup with an empty data volume.
CREATE DATABASE auth_db;
CREATE DATABASE expense_db;
CREATE DATABASE insight_db;
