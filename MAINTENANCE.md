# MAINTENANCE.md — DataShare

## Installation / démarrage (rappel)

```bash
# 1. Secrets
cp backend/.env.example backend/.env
# renseigner DB_PASSWORD et JWT_SECRET

# 2. Base
./scripts/setup-db.sh
# équivalent : docker compose --env-file backend/.env up -d --wait postgres

# 3. Backend
cd backend && ./mvnw spring-boot:run

# 4. Frontend
cd frontend && npm install && npm run dev
```

- Front : http://localhost:5173  
- API : http://localhost:8080  

## Mise à jour des dépendances

| Zone | Commande | Fréquence suggérée | Risques |
|------|----------|--------------------|---------|
| Front npm | `npm outdated` puis `npm update` / bumps ciblés | Mensuel, ou avant rendu | Breaking Vue/Vite/Cypress ; regresser E2E |
| Back Maven | `./mvnw versions:display-dependency-updates` | Mensuel | Spring Boot major = migration large |
| Images Docker | `postgres:16-alpine` (version pinnée) | À chaque CVE Postgres | Incompatibilité mineure ; tester Flyway |
| Node / JDK | Node 22 LTS, JDK 21 | Suivre LTS | Rebuild complet |

### Procédure

1. Créer une branche `chore/deps-…`  
2. Mettre à jour un périmètre à la fois (front **ou** back)  
3. Lancer `./mvnw test` et `npm test` / Cypress smoke  
4. Relire `npm audit` / notes de release  
5. Commit conventional : `chore(deps): …`

### Risques principaux

- `npm audit fix --force` peut casser le build  
- Spring Boot 3→4 / 4.x minors : changes Security & observabilité  
- Testcontainers nécessite Docker  

## Purge & stockage

- Cron US10 : tous les jours à 03:00 — fichiers expirés retirés du disque, `purged_at` renseigné  
- Répertoire : `STORAGE_PATH` (défaut `./data/uploads`) — sauvegarder si besoin avant wipe Docker  
- Suppression de compte (`DELETE /api/account`) : efface les fichiers disque du user puis le user en base  

## Monitoring (prod-like, simple)

Objectif : savoir si l’API et la BDD sont **vivantes**, être **alerté** si ça tombe, et (optionnel) voir des **courbes** JVM / HTTP. Pas d’APM type Datadog pour le MVP.

### 1. Ce que Spring Actuator expose déjà

Config dans `backend/src/main/resources/application.yml` + dépendance `micrometer-registry-prometheus`.  
Endpoints publics (voir `SecurityConfig` : `/actuator/**` en `permitAll` pour la démo).

| URL | Rôle | Exemple |
|-----|------|---------|
| `GET /actuator/health` | Statut global + détail **BDD**, disque, liveness/readiness | `curl -s localhost:8080/actuator/health \| python3 -m json.tool` |
| `GET /actuator/metrics` | Catalogue des métriques | `curl -s localhost:8080/actuator/metrics` |
| `GET /actuator/metrics/{name}` | Une métrique précise | `…/metrics/jvm.memory.used` · `http.server.requests` |
| `GET /actuator/prometheus` | Format scrape Prometheus | `curl -s localhost:8080/actuator/prometheus \| head` |
| `GET /actuator/info` | Infos app (vide par défaut) | — |

Réponse health attendue (extrait) :

```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": { "database": "PostgreSQL", "validationQuery": "isValid()" }
    },
    "diskSpace": { "status": "UP" },
    "livenessState": { "status": "UP" },
    "readinessState": { "status": "UP" }
  }
}
```

- `db` DOWN → Postgres inaccessible (conteneur stoppé, mauvais `.env`, port).  
- App DOWN mais Docker Postgres `healthy` → bug JVM / config Spring, pas la BDD.  
- Healthcheck Postgres déjà dans `docker-compose.yml` (`pg_isready`).

### 2. Couche alerte — Uptime Kuma (stack minimale)

Un seul conteneur UI : checks HTTP + notifications (Discord, e-mail, Slack…).

```bash
# Backend déjà lancé sur :8080
docker compose -f docker-compose.monitoring.yml up -d uptime-kuma
# UI : http://localhost:3001  → créer le compte admin au 1er lancement
```

Dans Kuma, créer un monitor :

| Champ | Valeur locale |
|-------|----------------|
| Type | HTTP(s) |
| URL | `http://host.docker.internal:8080/actuator/health` |
| Intervalle | 60 s |
| Mot-clé / JSON (optionnel) | `"status":"UP"` |
| Heartbeat | 3 échecs → Down |

Puis **Notifications** → Discord webhook ou SMTP.  
Sur un VPS : remplacer l’URL par `https://api.tondomaine.fr/actuator/health` (ou IP publique + reverse proxy).

Phrase orale : « Je ne surveille pas seulement que le process tourne : Kuma appelle le health Actuator, qui vérifie aussi la connexion PostgreSQL. »

### 3. Couche métriques — Prometheus + Grafana (optionnel)

```bash
docker compose -f docker-compose.monitoring.yml --profile metrics up -d
```

| Service | URL | Rôle |
|---------|-----|------|
| Prometheus | http://localhost:9090 | Scrape `/actuator/prometheus` (config `docs/monitoring/prometheus.yml`) |
| Grafana | http://localhost:3000 | Dashboards (login `admin` / mdp `GRAFANA_ADMIN_PASSWORD` ou `datashare`) |

Dans Grafana : **Connections → Data sources → Prometheus** → URL `http://prometheus:9090` → Save.  
**Explore → Code**, métriques fichiers (redémarrer le backend après un changement de code) :

```promql
datashare_uploads_accepted_total
datashare_uploads_rejected_total
datashare_storage_bytes
datashare_files_active
datashare_files_purged_total
datashare_downloads_total
```

`datashare_uploads_rejected_total` a une étiquette `reason` : `extension` (toute la liste, pas seulement `.exe` / `.sh`), `content` (script ou binaire renommé), `size` (plus de 1 Go).

Arrêt :

```bash
docker compose -f docker-compose.monitoring.yml --profile metrics down
# ou seulement Kuma :
docker compose -f docker-compose.monitoring.yml stop uptime-kuma
```

### 4. Ce que ça prouve / limites

| Couvert | Non couvert (pistes) |
|---------|----------------------|
| API up + BDD joignable | Antivirus upload, rate limit |
| Alerte si down > ~3 min | Traçage distribué (OpenTelemetry) |
| Métriques JVM / latence HTTP | Logs centralisés (Loki / ELK) |
| Healthcheck Postgres Docker | Auth durcie sur Actuator en prod |

**Prod réelle :** passer `management.endpoint.health.show-details: when_authorized` et restreindre `/actuator/**` (réseau privé ou Basic Auth) — aujourd’hui `always` + `permitAll` pour la démo locale / oral.

## Configuration sensible

- Ne jamais committer `backend/.env`  
- Rotation JWT_SECRET = invalidation de toutes les sessions (JWT en sessionStorage navigateur)  
- En prod réelle : `management.endpoint.health.show-details: when_authorized` (aujourd’hui `always` pour la démo locale)  

## Conventional commits (plus)

Exemples déjà utilisés : `feat:`, `docs:`, `build:`, `chore:`.