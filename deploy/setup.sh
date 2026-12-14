#!/usr/bin/env bash
# One-time setup on the server for the GitHub Actions deploy (see deploy/README.md). It
#   - makes ~/apps/app2/.env, the file the app container reads, with random secrets inside
#   - starts Pingo's own database (PostgreSQL with PostGIS) and Redis from deploy/docker-compose.yml
#
# Run it ON THE SERVER, from a copy of this folder:
#
#   scp -r deploy you@your-server:pingo-deploy                  # on your computer, inside the repo
#   ssh you@your-server 'bash pingo-deploy/setup.sh pingo.example.com'
#
# ~/apps/app2 is the folder the workflow reads (.github/workflows/deploy.yml). To use another folder,
# pass it as the second argument and change the workflow to match.
# Safe to run twice: it never overwrites an existing .env.
set -euo pipefail

usage="usage: setup.sh your.domain.example [directory]"
domain="${1:?$usage}"
dir="${2:-$HOME/apps/app2}"
here="$(cd "$(dirname "$0")" && pwd)"

[[ "$domain" =~ ^[A-Za-z0-9]([A-Za-z0-9.-]*[A-Za-z0-9])?$ ]] || { echo "that does not look like a domain: $domain" >&2; exit 1; }
command -v docker >/dev/null || { echo "Docker is not installed" >&2; exit 1; }
docker compose version >/dev/null 2>&1 || { echo "Docker Compose v2 is missing (docker compose version)" >&2; exit 1; }
command -v openssl >/dev/null || { echo "openssl is missing" >&2; exit 1; }
[ -f "$here/docker-compose.yml" ] || { echo "docker-compose.yml is not next to setup.sh: copy the whole deploy folder" >&2; exit 1; }

# The app container runs on Docker's default network and reaches the database and Redis at this address.
gateway="$(docker network inspect bridge --format '{{(index .IPAM.Config 0).Gateway}}')"
[[ "$gateway" =~ ^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+$ ]] || { echo "could not read the address of Docker's default network (got: $gateway)" >&2; exit 1; }

if [ -e "$dir/.env" ]; then
  echo "$dir/.env already exists; not overwriting it (it holds your database password)" >&2
  exit 1
fi
# certs is mounted into the container by the workflow; making it here keeps Docker from making it as root.
mkdir -p "$dir/certs"

key="$(openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 2>/dev/null)"
body() { grep -v -- '-----' | tr -d '\n'; }
umask 077
cat > "$dir/.env" <<ENV
# Read by the app container (docker run --env-file) and by docker-compose.yml.
# One KEY=value per line: no quotes, no spaces around =, no comment after a value.
# The app sees a change only after the next deploy, because docker run reads this file once.
SPRING_PROFILES_ACTIVE=prod
PORT=8090
CORS_ALLOWED_ORIGINS=https://$domain
DB_URL=jdbc:postgresql://$gateway:5433/pingo
DB_USERNAME=pingo
DB_PASSWORD=$(openssl rand -hex 24)
DB_POOL_SIZE=5
REDIS_HOST=$gateway
REDIS_PORT=6380
REDIS_PASSWORD=$(openssl rand -hex 24)
JWT_PRIVATE_KEY=$(printf '%s\n' "$key" | body)
JWT_PUBLIC_KEY=$(printf '%s\n' "$key" | openssl pkey -pubout | body)
# Leave true until you have made your own account, then set false and deploy again.
REGISTRATION_OPEN=true
# For docker-compose.yml: the address the database and Redis ports are published on.
DOCKER_GATEWAY=$gateway
# Optional. Add a line only when you have a value: an empty line would replace the default.
# MAPBOX_ACCESS_TOKEN=
# GEOCODER_USER_AGENT=pingo-yourname/1.0
ENV

cp "$here/docker-compose.yml" "$dir/docker-compose.yml"
echo "Wrote $dir/.env (only you can read it). Starting the database and Redis; the first build takes a minute or two."
(cd "$dir" && docker compose up -d --build --wait)

echo
echo "Done."
echo "  database  PostgreSQL with PostGIS on $gateway:5433"
echo "  redis     $gateway:6380"
echo "Next: the nginx site and certificate, then the GitHub secrets (deploy/README.md)."
