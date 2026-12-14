#!/usr/bin/env bash
# Writes .env for docker-compose.prod.yml with a random database password and JWT key pair.
# usage: scripts/make_env.sh your.domain.example
set -euo pipefail
cd "$(dirname "$0")/.."
domain="${1:?usage: scripts/make_env.sh your.domain.example}"
if [ -e .env ]; then
  echo ".env already exists; not overwriting it (it holds your database password)" >&2
  exit 1
fi
key="$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 2>/dev/null)"
body() { grep -v -- '-----' | tr -d '\n'; }
umask 077
cat > .env <<ENV
DOMAIN=$domain
DB_PASSWORD=$(openssl rand -hex 24)
JWT_PRIVATE_KEY=$(printf '%s\n' "$key" | body)
JWT_PUBLIC_KEY=$(printf '%s\n' "$key" | openssl pkey -pubout | body)
# Leave true until you have made your own account, then set false and run: docker compose -f docker-compose.prod.yml up -d
REGISTRATION_OPEN=true
# Optional: address search through Mapbox (otherwise OpenStreetMap is used)
# MAPBOX_ACCESS_TOKEN=
# Optional: name sent to OpenStreetMap address search
# GEOCODER_USER_AGENT=pingo-yourname/1.0
ENV
echo "wrote .env for $domain"
