#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

if [[ ! -f .env ]]; then
  echo "Missing .env. Run deploy/scripts/setup-vps.sh first." >&2
  exit 1
fi

env_value() {
  local value
  value="$(sed -n "s/^$1=//p" .env | head -n 1)"
  if [[ -z "$value" ]]; then
    printf 'Missing %s in .env.\n' "$1" >&2
    exit 1
  fi
  printf '%s' "$value"
}

app_db_user="$(env_value APP_DB_USER)"
app_db_password="$(env_value APP_DB_PASSWORD)"
app_db_name="$(env_value APP_DB_NAME)"
keycloak_db_user="$(env_value KEYCLOAK_DB_USER)"
keycloak_db_password="$(env_value KEYCLOAK_DB_PASSWORD)"
keycloak_db_name="$(env_value KEYCLOAK_DB_NAME)"

backup_dir="$ROOT_DIR/backups"
mkdir -p "$backup_dir"
chmod 700 "$backup_dir"
backup_file="$backup_dir/topicos2-$(date -u +%Y%m%dT%H%M%SZ)-$$.sql.gz"
temporary_file="${backup_file}.tmp"
trap 'rm -f -- "$temporary_file"' EXIT

{
  printf '\\connect %s\n' "$app_db_name"
  docker compose exec -T \
    -e "PGPASSWORD=$app_db_password" \
    postgres pg_dump --no-owner --no-acl --username="$app_db_user" --dbname="$app_db_name"
  printf 'GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO "%s";\n' "$app_db_user"
  printf 'GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO "%s";\n' "$app_db_user"
  printf 'GRANT USAGE, CREATE ON SCHEMA public TO "%s";\n' "$app_db_user"
  printf '\\connect %s\n' "$keycloak_db_name"
  docker compose exec -T \
    -e "PGPASSWORD=$keycloak_db_password" \
    postgres pg_dump --no-owner --no-acl --username="$keycloak_db_user" --dbname="$keycloak_db_name"
  printf 'GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO "%s";\n' "$keycloak_db_user"
  printf 'GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO "%s";\n' "$keycloak_db_user"
  printf 'GRANT USAGE, CREATE ON SCHEMA public TO "%s";\n' "$keycloak_db_user"
} | gzip -c > "$temporary_file"

mv -- "$temporary_file" "$backup_file"
trap - EXIT
chmod 600 "$backup_file"
printf 'Database backup created: %s\n' "$backup_file"
