# Despliegue en el VPS (systemd + nginx)

El workflow `.github/workflows/deploy.yml` compila, prueba y sube `app.jar` a
`$DEPLOY_PATH/releases/<commit>/`, activa la release con el symlink `current`, reinicia el servicio
con systemd, comprueba `/actuator/health` y, si falla, vuelve a la release anterior. Conserva las 3 últimas.

Estos pasos se hacen **una sola vez** en el servidor (ajusta rutas si cambias `DEPLOY_PATH`).

## 1. Requisitos

```bash
sudo apt install openjdk-21-jre-headless nginx postgresql curl rsync
```

## 2. Usuarios y directorios

```bash
sudo useradd --system --no-create-home --shell /usr/sbin/nologin tienda-ana-api
sudo mkdir -p /var/www/api.boutiqueana.com.pe/releases /etc/tienda-ana-api
sudo chown -R deploy:tienda-ana-api /var/www/api.boutiqueana.com.pe   # "deploy" = el usuario de SSH_USER
sudo chmod -R 750 /var/www/api.boutiqueana.com.pe
```

El servicio corre con `tienda-ana-api` (sin privilegios, solo lectura sobre los JAR); el usuario de despliegue
es el único que escribe en `releases/`.

## 3. Base de datos

```bash
sudo -u postgres psql <<'SQL'
CREATE ROLE tienda_ana LOGIN PASSWORD 'cambiar-por-una-clave-larga';
CREATE DATABASE tienda_ana OWNER tienda_ana;
SQL
```

La migración `V1` ejecuta `CREATE EXTENSION unaccent`. En PostgreSQL ≥ 13 es una extensión *trusted*, así que
el dueño de la base puede crearla sin ser superusuario. En producción solo se aplican `db/migration`; los datos
semilla (`db/seed`) **no** se cargan.

## 4. Variables de entorno (sin secretos en el repo)

```bash
sudo cp deploy/tienda-ana-api.env.example /etc/tienda-ana-api/tienda-ana-api.env
sudo chown root:tienda-ana-api /etc/tienda-ana-api/tienda-ana-api.env
sudo chmod 640 /etc/tienda-ana-api/tienda-ana-api.env
sudo nano /etc/tienda-ana-api/tienda-ana-api.env    # DB_URL, DB_USER, DB_PASSWORD, CORS_ALLOWED_ORIGINS, PORT
```

`DB_URL`, `DB_USER`, `DB_PASSWORD` y `CORS_ALLOWED_ORIGINS` son obligatorios con el perfil `prod`: sin ellos la
aplicación no arranca (y el despliegue revierte).

## 5. Servicio systemd

```bash
sudo cp deploy/tienda-ana-api.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable tienda-ana-api
```

No lo inicies todavía: no existe `current/app.jar` hasta el primer despliegue.

## 6. Permiso para reiniciar el servicio (sin contraseña)

El workflow ejecuta `sudo systemctl restart tienda-ana-api` por SSH. Concede solo ese comando:

```bash
echo 'deploy ALL=(root) NOPASSWD: /usr/bin/systemctl restart tienda-ana-api' | sudo tee /etc/sudoers.d/tienda-ana-api
sudo chmod 440 /etc/sudoers.d/tienda-ana-api
sudo visudo -c
```

## 7. Reverse proxy nginx

```bash
sudo cp deploy/nginx-api.boutiqueana.com.pe.conf /etc/nginx/sites-available/api.boutiqueana.com.pe
sudo ln -s /etc/nginx/sites-available/api.boutiqueana.com.pe /etc/nginx/sites-enabled/
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d api.boutiqueana.com.pe
```

El DNS de `api.boutiqueana.com.pe` debe apuntar al VPS. La app usa `forward-headers-strategy: native` en `prod`,
así que respeta `X-Forwarded-*`.

## 8. Variables y secretos de GitHub

| Tipo | Nombre | Valor |
|---|---|---|
| Variable | `DEPLOY_PATH` | `/var/www/api.boutiqueana.com.pe` (por defecto) |
| Variable | `APP_PORT` | `4004` (por defecto; el frontend usa 4003) |
| Variable | `APP_NAME` | `tienda-ana-api` (por defecto; nombre del servicio systemd) |
| Secret | `SSH_KEY` | clave privada del usuario de despliegue |
| Secret | `SSH_USER` | usuario de despliegue |
| Secret | `VPS_HOST` | IP o host del VPS |

## Operación

```bash
systemctl status tienda-ana-api
journalctl -u tienda-ana-api -f
readlink /var/www/api.boutiqueana.com.pe/current      # release activa
curl http://127.0.0.1:4004/actuator/health
```

Rollback manual: apunta `current` a otra carpeta de `releases/` y reinicia el servicio.

> Las migraciones Flyway **no** se revierten con el rollback del JAR. Escribe migraciones compatibles con la
> versión anterior (añadir antes de quitar) para que volver atrás sea seguro.
