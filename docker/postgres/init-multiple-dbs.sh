#!/bin/bash
# Initialize multiple PostgreSQL databases with separate users for OutageWatch

set -e
set -u

function create_user_and_db() {
  local database=$1
  local username=$2
  local password=$3

  echo "Creating user and database: $database for $username"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE USER ${username} WITH PASSWORD '${password}';
    CREATE DATABASE ${database} OWNER ${username};
    GRANT ALL PRIVILEGES ON DATABASE ${database} TO ${username};
EOSQL

  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname "$database" <<-EOSQL
    GRANT ALL ON SCHEMA public TO ${username};
    ALTER SCHEMA public OWNER TO ${username};
EOSQL
}

create_user_and_db "subscriber_db" "subscriber_user" "subscriber_pass"
create_user_and_db "report_db" "report_user" "report_pass"
create_user_and_db "insights_db" "insights_user" "insights_pass"

echo "All databases created successfully."
