# Deploying PrintPadi (Java / TomEE) to a VPS

The app is a single WAR on Apache TomEE 10 Plume, fronted by nginx + TLS, with
PostgreSQL and (optionally) Cloudflare R2 for customer files. Target: a small
VPS with **2 GB+ RAM** (TomEE + JVM want ~512 MB–1 GB; Postgres the rest).

## 0. Build the WAR

```bash
export PATH=$HOME/tools/apache-maven-3.9.16/bin:$PATH
mvn clean package          # -> target/printpadi.war  (runs the test suite)
```

## 1. Provision the VPS

```bash
# Docker (simplest — the image bundles TomEE + JDBC driver + datasource)
sudo apt update && sudo apt install -y docker.io nginx certbot python3-certbot-nginx
# PostgreSQL: either a container, a managed DB, or:
sudo apt install -y postgresql
sudo -u postgres createuser printpadi --pwprompt
sudo -u postgres createdb printpadi -O printpadi
```

## 2. Configure secrets

```bash
sudo cp .env.example /etc/printpadi.env
sudo chmod 600 /etc/printpadi.env
sudo nano /etc/printpadi.env      # fill in DB_PASSWORD, Paystack, R2, Brevo, DASHBOARD_PASSWORD
```

The container reads `jdbc/printpadi` from `DB_URL`/`DB_USER`/`DB_PASSWORD`
(see `deploy/tomee.xml`); the app reads the rest of the vars directly.

## 3. Build image & run under systemd

```bash
sudo docker build -t printpadi:latest .
sudo cp deploy/printpadi.service /etc/systemd/system/
sudo systemctl daemon-reload && sudo systemctl enable --now printpadi
curl -s localhost:8080/ | head        # app should answer on the loopback
```

## 4. nginx + TLS

```bash
sudo cp deploy/nginx.conf /etc/nginx/sites-available/printpadi
sudo ln -s /etc/nginx/sites-available/printpadi /etc/nginx/sites-enabled/
# edit server_name to your domain, then:
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d <your-domain>
```

## 5. Point Paystack at production

- Live webhook URL: `https://<your-domain>/webhooks/paystack/` — the raw body
  must arrive unmodified for the HMAC-SHA512 check (nginx config disables
  buffering on that location).
- Swap TEST keys for LIVE keys in `/etc/printpadi.env`, then
  `sudo systemctl restart printpadi`.

## Schema

`persistence.xml` currently uses `create-or-extend-tables` so the schema is
built on first boot — fine for first deploy. For controlled upgrades later,
generate DDL and switch to `none`; unlike the Django app there is no migration
framework, so review schema changes before shipping a column drop.

## Launch checklist (carried over from the Django app)

1. Paystack LIVE keys + live webhook registered.
2. Domain in nginx + TLS via certbot; `SITE_BASE_URL` correct.
3. **Rotate every credential** (R2 token, Brevo SMTP key, Postgres password) —
   the old ones were shared during development.
4. Real prices / zones / pickups / notify-email set in `/dashboard`.
5. Change `DASHBOARD_PASSWORD` off the default.

## The Django→Java operational differences

- **File purge** ("delete customer files 24h after completion") is a real
  container timer (`@Schedule` EJB), not the healthz-piggyback sweep the free
  Render tier forced. No uptime pinger is needed for correctness.
- No `collectstatic`/build-time migration step; the WAR is self-contained.
