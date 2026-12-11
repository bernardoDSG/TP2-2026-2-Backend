#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

for command_name in docker openssl; do
  if ! command -v "$command_name" >/dev/null 2>&1; then
    printf 'Required command not found: %s\n' "$command_name" >&2
    exit 1
  fi
done

if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose v2 plugin is required." >&2
  exit 1
fi

if ! docker info >/dev/null 2>&1; then
  echo "Docker is installed but its daemon is unavailable. Start Docker Desktop/Engine and retry." >&2
  exit 1
fi

umask 077
if [[ ! -f .env ]]; then
  cp .env.example .env
fi

set_env_if_generate() {
  local key="$1"
  local value="$2"
  local current
  current="$(sed -n "s/^${key}=//p" .env | head -n 1)"
  if [[ "$current" == "GENERATE" || -z "$current" ]]; then
    if grep -q "^${key}=" .env; then
      sed -i "s|^${key}=.*|${key}=${value}|" .env
    else
      printf '%s=%s\n' "$key" "$value" >> .env
    fi
  fi
}

set_env_if_generate POSTGRES_ADMIN_PASSWORD "$(openssl rand -hex 32)"
set_env_if_generate APP_DB_PASSWORD "$(openssl rand -hex 32)"
set_env_if_generate KEYCLOAK_DB_PASSWORD "$(openssl rand -hex 32)"
set_env_if_generate FRONTEND_CONTEXT "../TP2-2026-2-Frontend/frontend-tp2"
set_env_if_generate KEYCLOAK_ADMIN_PASSWORD "$(openssl rand -hex 32)"
set_env_if_generate KEYCLOAK_CLIENT_SECRET "$(openssl rand -hex 32)"
set_env_if_generate INITIAL_ADMIN_PASSWORD "$(openssl rand -hex 32)"
set_env_if_generate S3_ACCESS_KEY "$(openssl rand -hex 10)"
set_env_if_generate S3_SECRET_KEY "$(openssl rand -hex 32)"
set_env_if_generate RABBITMQ_PASSWORD "$(openssl rand -hex 32)"
chmod 600 .env

value_from_env() {
  sed -n "s/^$1=//p" .env | head -n 1
}

client_secret="$(value_from_env KEYCLOAK_CLIENT_SECRET)"
s3_access_key="$(value_from_env S3_ACCESS_KEY)"
s3_secret_key="$(value_from_env S3_SECRET_KEY)"
frontend_context="$(value_from_env FRONTEND_CONTEXT)"
if [[ -z "$client_secret" || -z "$s3_access_key" || -z "$s3_secret_key" ]]; then
  echo "A required generated secret is missing from .env." >&2
  exit 1
fi
if [[ -z "$frontend_context" || ! -f "$frontend_context/Dockerfile.vps" ]]; then
  echo "Frontend Dockerfile not found. Set FRONTEND_CONTEXT in .env to the frontend-tp2 directory." >&2
  exit 1
fi

realm_source="topicos2-backend/src/main/resources/keycloak/ecommerce-realm.json"
if ! grep -q '__KEYCLOAK_CLIENT_SECRET__' "$realm_source"; then
  echo "The Keycloak realm template does not contain its client-secret marker." >&2
  exit 1
fi

mkdir -p .local/keycloak-import .local/secrets
chmod 700 .local .local/secrets
chmod 755 .local/keycloak-import
sed "s/__KEYCLOAK_CLIENT_SECRET__/${client_secret}/g" "$realm_source" \
  > .local/keycloak-import/ecommerce-realm.json
chmod 644 .local/keycloak-import/ecommerce-realm.json
printf '{"identities":[{"name":"vps-backend","credentials":[{"accessKey":"%s","secretKey":"%s"}],"actions":["Admin","Read","Write","List"]}]}\n' \
  "$s3_access_key" "$s3_secret_key" > .local/secrets/seaweed-s3.json
chmod 644 .local/secrets/seaweed-s3.json

echo "Local VPS configuration is ready."
echo "Generated credentials are stored in the ignored .env file."
echo "Review .env and configure Mercado Pago credentials and a public HTTPS webhook URL before enabling checkout."
