#!/bin/bash
# Initialize multiple PostgreSQL databases with separate users for OutageWatch

set -e
set -u

function create_user_and_db() {
  local database=$1
  local username=$2
  local password=$3

  echo "Creating database: $database"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE USER ${username} WITH PASSWORD '${password}';
    CREATE DATABASE ${database};
    GRANT ALL PRIVILEGES ON DATABASE ${database} TO ${username};
EOSQL
}

create_user_and_db "subscriber_db" "subscriber_user" "subscriber_pass"
create_user_and_db "report_db" "report_user" "report_pass"
create_user_and_db "insights_db" "insights_user" "insights_pass"

echo "All databases created successfully."