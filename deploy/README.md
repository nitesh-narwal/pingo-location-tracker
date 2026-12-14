# Deploy Pingo on your own server

For a server that already runs nginx (for example an Oracle Cloud free-tier VM), with GitHub Actions
doing the updates. The Android app then connects to `https://your.domain`.

Every push to `main` runs [`.github/workflows/deploy.yml`](../.github/workflows/deploy.yml):

```mermaid
flowchart LR
  push["git push to main"] --> mvn["GitHub Actions<br/>mvn package<br/>(tests skipped)"]
  mvn --> build["docker build<br/>from the Dockerfile"]
  build --> hub["Docker Hub<br/>user/image:latest"]
  hub --> ssh["SSH to your server<br/>docker pull, stop, rm,<br/>docker run"]
```

And this is what runs on the server afterwards:

```mermaid
flowchart LR
  phone["Phone or browser"] -->|"HTTPS :443"| nginx
  subgraph server["Your server"]
    nginx["nginx<br/>(already there)"] -->|"127.0.0.1:8090"| app["Pingo container<br/>docker run --env-file .env"]
    app -->|"172.17.0.1:5433"| db[("pingo-db<br/>PostgreSQL and PostGIS")]
    app -->|"172.17.0.1:6380"| redis[("pingo-redis<br/>Redis")]
  end
```

The app container comes from the workflow. The database and Redis are started once by `setup.sh` from
[`docker-compose.yml`](./docker-compose.yml) in this folder, and keep running by themselves.

## What goes where

| Place | Put there | Never put there |
|---|---|---|
| GitHub | this whole repo: code, `deploy/`, `.github/workflows/`. The six secrets below | `.env`, `android/keystore/`, the APK |
| Docker Hub | the image the workflow pushes. It holds the built app and no secrets | |
| Server | `~/apps/app2/.env` (made once by `setup.sh`, stays on the server), `~/apps/app2/docker-compose.yml` (database and Redis), one nginx site file | source code (not needed) |
| Phone | `pingo.apk`, then type `https://your.domain` | |

**Your existing `postgres:17.6` container cannot be used.** Pingo needs the PostGIS extension and the plain
postgres image does not have it. `docker-compose.yml` starts Pingo's own database (official postgres plus
PostGIS) on port 5433, reachable only from the server itself. Your old one stays as it is.
That old container publishes `0.0.0.0:5432`: make sure your Oracle security list has no rule for port 5432, or
publish it as `127.0.0.1:5432:5432`.

## 1. Before you start

- `uname -m` on the server prints `x86_64`. The workflow builds an x86 image, so an ARM VM would fail with `exec format error`.
- `docker compose version` shows v2.17 or newer, and your user can run `docker` without `sudo` (`groups` lists `docker`).
- A domain name for Pingo, for example `pingo.example.com`, with an A record to the server's public IP
  (no domain: a free `name.duckdns.org` works). The app only accepts `https://` for servers on the internet.
- Oracle Cloud console, your VCN security list: ingress TCP 80 and 443 (probably there already for nginx).
  Do not open 8090, 5433, 6380 or 5432. A reserved public IP keeps the address if the VM is ever recreated.
- A Docker Hub account. Make an access token (Account settings, Personal access tokens, Read and Write): it goes in
  the `DOCKER_PASSWORD` secret, never your password.
- On a 1 GB server add swap first: `sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile`
- The pipeline skips the tests, so run `./mvnw test` on your computer before you push.

## 2. Server, once

From your computer, inside this repo:

```bash
scp -r deploy you@server:pingo-deploy
ssh you@server 'bash pingo-deploy/setup.sh pingo.example.com'
```

`setup.sh` makes `~/apps/app2/` (the folder the workflow reads), writes `.env` there with random secrets, and
starts the database and Redis. It never overwrites an existing `.env`. The first run builds the PostGIS image,
which takes a minute or two.

Then, on the server, the nginx site and the HTTPS certificate:

```bash
sudo cp ~/pingo-deploy/nginx-pingo.conf /etc/nginx/conf.d/pingo.conf
sudo sed -i 's/pingo.example.com/YOUR.DOMAIN/' /etc/nginx/conf.d/pingo.conf     # your real domain
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d YOUR.DOMAIN                                              # HTTPS certificate, renews itself
rm -rf ~/pingo-deploy
```

## 3. GitHub, once

Make a repository (private is fine) and push this project. Check first that no secret goes along:
`git status` must not list `.env`, `android/keystore/` or any `.apk`.

```bash
git init -b main && git add . && git commit -m "Pingo"
git remote add origin git@github.com:YOU/pingo.git && git push -u origin main
```

The first run will fail until the secrets exist. Make a key that is used for deploying only:

```bash
ssh-keygen -t ed25519 -N "" -C pingo-deploy -f pingo-deploy
ssh-copy-id -i pingo-deploy.pub you@server        # or add the .pub line to ~/.ssh/authorized_keys on the server
```

Repository, Settings, Secrets and variables, Actions, new repository secret:

| Secret | Value |
|---|---|
| `DOCKER_USERNAME` | your Docker Hub user name |
| `DOCKER_PASSWORD` | the Docker Hub access token |
| `OCI_HOST` | server IP or name |
| `OCI_USER` | the SSH user |
| `OCI_SSH_KEY` | the whole content of the private file `pingo-deploy`, with its first and last line |
| `OCI_CONTAINER_NAME` | a name for the container, for example `pingo` |

Then delete `pingo-deploy` and `pingo-deploy.pub` from your computer.

The image is pushed as `DOCKER_USERNAME/IMAGE_NAME:latest`, where `IMAGE_NAME` is set at the top of the workflow.
Give it a name that only Pingo uses: two projects that push the same name replace each other's image.

The workflow runs on every push to `main`. To deploy again without a code change, open the Actions tab, pick the
latest run and **Re-run all jobs**, or push an empty commit: `git commit --allow-empty -m "deploy" && git push`.

## 4. Check it

```bash
curl https://YOUR.DOMAIN/actuator/health                  # {"status":"UP"}
python3 scripts/smoke_test.py https://YOUR.DOMAIN         # makes and deletes a throwaway account
```

On the server: `docker ps` lists the container, and `docker logs -f pingo` (your `OCI_CONTAINER_NAME`) shows what it says.

## 5. Phone

Install `android/dist/pingo.apk`, open it, type `https://YOUR.DOMAIN`, Connect, Create an account.
No new APK is needed when the server changes. Then close registration so strangers cannot sign up:

```bash
sed -i 's/^REGISTRATION_OPEN=.*/REGISTRATION_OPEN=false/' ~/apps/app2/.env
```

and deploy again (**Re-run all jobs**). A container reads `.env` only when it is created: `docker restart` does not
pick up the change, a new deploy does.

## Everyday

```bash
docker logs -f pingo                                          # what the app says
docker ps
cd ~/apps/app2 && docker compose ps                           # database and Redis
cd ~/apps/app2 && docker compose exec -T db pg_dump -U pingo pingo | gzip > ~/pingo-$(date +%F).sql.gz   # backup; copy it off the server
cd ~/apps/app2 && docker compose build --pull db && docker compose up -d db     # newer PostgreSQL 17 and PostGIS packages
```

A cron line for a nightly backup: `0 3 * * * cd ~/apps/app2 && docker compose exec -T db pg_dump -U pingo pingo | gzip > ~/backups/pingo-$(date +\%F).sql.gz`

Only `latest` is pushed, so there is no older image to go back to. To roll back, revert the commit on `main` and push.

To start the container by hand, with the same command the workflow runs:

```bash
docker pull DOCKER_USERNAME/IMAGE_NAME:latest
docker rm -f pingo
docker run -d --name pingo --restart unless-stopped \
  --env-file ~/apps/app2/.env -v ~/apps/app2/certs:/app/certs:ro \
  -p 8090:8090 DOCKER_USERNAME/IMAGE_NAME:latest
```

## If something fails

| You see | Cause and fix |
|---|---|
| `unauthorized` or `denied` when the workflow logs in or pushes | `DOCKER_USERNAME` or `DOCKER_PASSWORD` is wrong, or the token has no Write permission |
| `unable to authenticate` in the SSH step | `OCI_SSH_KEY` is not the whole private key, or its public half is not in `~/.ssh/authorized_keys` of `OCI_USER` on the server. Check `OCI_HOST` and `OCI_USER` too |
| `open /home/.../apps/app2/.env: no such file or directory` | `setup.sh` was not run, or it ran as another user than `OCI_USER` |
| `pull access denied` on the server | the Docker Hub repository is private: make it public, or run `docker login` once on the server |
| `exec format error` in `docker logs` | the server is ARM. The workflow builds an x86 image |
| `port is already allocated` for 8090 | another container uses it. Change `-p` in the workflow, `PORT` in `.env` and the port in the nginx site, all three to the same number |
| `address already in use` for 5433 or 6380 | change the number in `~/apps/app2/docker-compose.yml`, and `DB_URL` or `REDIS_PORT` in `.env` |
| `extension "postgis" is not available` | the app is pointed at a plain postgres: `DB_URL` must be `jdbc:postgresql://172.17.0.1:5433/pingo` |
| `Connection refused` or a timeout to `172.17.0.1` | the database or Redis is not running (`cd ~/apps/app2 && docker compose ps`), or Docker's default network has another address: compare `docker network inspect bridge` with `DB_URL`, `REDIS_HOST` and `DOCKER_GATEWAY` in `.env` |
| 502 from nginx | the app is still starting (a small server needs a minute or two) or it stopped: `docker logs pingo`. `PORT=8090` must be in `.env` |
| The container stops at once | `docker logs pingo` says why, most often a wrong value in `.env` |
| App says it cannot connect, or the setup screen refuses the address | the address must start with `https://` and the certificate must be valid |
| Everyone is signed out after each deploy | `JWT_PRIVATE_KEY` or `JWT_PUBLIC_KEY` is missing from `.env` |
| A change in `.env` does nothing | the container reads `.env` when it is created: deploy again |
| Changing `DB_PASSWORD` in `.env` breaks the database | the password is only read when the database is first created; change it inside PostgreSQL instead |

## Optional hardening

- The workflow publishes the app on all addresses (`-p 8090:8090`). Nothing but nginx needs to reach it, so
  `-p 127.0.0.1:8090:8090` is tighter. The security list keeps 8090 closed either way.
- The SSH step does not check the server's host key. The action takes a `fingerprint` input for that.
