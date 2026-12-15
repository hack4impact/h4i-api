#!/bin/sh
set -e
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" \
	-v migrator_password="$MIGRATOR_PASSWORD" \
	-v api_password="$API_DB_PASSWORD" <<'SQL'
CREATE ROLE h4i_migrator LOGIN PASSWORD :'migrator_password';
CREATE ROLE h4i_api LOGIN PASSWORD :'api_password';
CREATE DATABASE h4i_staging OWNER h4i_migrator;
REVOKE ALL ON DATABASE h4i_staging FROM PUBLIC;
GRANT CONNECT ON DATABASE h4i_staging TO h4i_api;
\connect h4i_staging
GRANT USAGE ON SCHEMA public TO h4i_api;
ALTER DEFAULT PRIVILEGES FOR ROLE h4i_migrator IN SCHEMA public
	GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO h4i_api;
SQL
