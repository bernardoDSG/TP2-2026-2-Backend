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

keycloak_admin_username="$(env_value KEYCLOAK_ADMIN_USERNAME)"
keycloak_admin_password="$(env_value KEYCLOAK_ADMIN_PASSWORD)"
initial_admin_email="$(env_value INITIAL_ADMIN_EMAIL)"

read -r -s -p "New password for ${initial_admin_email}: " new_password
printf '\n'
if [[ ${#new_password} -lt 12 ]]; then
  echo "Use a password with at least 12 characters." >&2
  exit 1
fi

docker compose exec -T \
  -e "KEYCLOAK_ADMIN_USERNAME=$keycloak_admin_username" \
  -e "KEYCLOAK_ADMIN_PASSWORD=$keycloak_admin_password" \
  -e "INITIAL_ADMIN_EMAIL=$initial_admin_email" \
  -e "NEW_ADMIN_PASSWORD=$new_password" \
  keycloak bash -ec '
    config=/tmp/kcadm.config
    trap "rm -f \"$config\"" EXIT
    /opt/keycloak/bin/kcadm.sh config credentials --config "$config" \
      --server http://localhost:8080 --realm master \
      --user "$KEYCLOAK_ADMIN_USERNAME" --password "$KEYCLOAK_ADMIN_PASSWORD"
    /opt/keycloak/bin/kcadm.sh set-password --config "$config" \
      --server http://localhost:8080 --realm ecommerce \
      --username "$INITIAL_ADMIN_EMAIL" --new-password "$NEW_ADMIN_PASSWORD"
  '
unset new_password
echo "Initial application administrator password changed."
