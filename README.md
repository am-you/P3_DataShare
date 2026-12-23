# DataShare

Application de partage de fichiers (P3 OpenClassrooms) : envoi avec ou sans compte, lien public de téléchargement, historique, tags, mot de passe fichier, expiration et purge.

**Dépôt :** https://github.com/am-you/P3_DataShare

## Stack

- **Backend :** Spring Boot 4 / Java 21 · JWT · Flyway · PostgreSQL 16
- **Frontend :** Vue 3 · Vite · TypeScript · Pinia
- **Qualité :** JUnit / Mockito / Testcontainers / JaCoCo · Cypress · k6 · Lighthouse

## Prérequis

- Docker Desktop
- JDK 21
- Node.js 22+
- Maven Wrapper inclus (`backend/mvnw`)

## Installation & exécution

```bash
# 1. Secrets
cp backend/.env.example backend/.env
# renseigner DB_PASSWORD et JWT_SECRET (≥ 32 caractères)

# 2. Base PostgreSQL
./scripts/setup-db.sh

# 3. Backend — http://localhost:8080
cd backend && ./mvnw spring-boot:run

# 4. Frontend — http://localhost:5173
cd frontend && npm install && npm run dev
```

Health : `curl -s http://localhost:8080/actuator/health`  
Monitoring (Kuma / Prometheus) : voir [MAINTENANCE.md](MAINTENANCE.md#monitoring-prod-like-simple) · `docker-compose.monitoring.yml`

## User Stories

| US | Description |
|----|-------------|
| US01–US06 | MVP : upload, download, auth, historique, suppression |
| US07–US10 | Options : anonyme, tags, mdp fichier, purge quotidienne |

## Documentation

| Fichier | Contenu |
|---------|---------|
| [docs/conception.md](docs/conception.md) | Architecture & choix techniques |
| [docs/documentation-technique.html](docs/documentation-technique.html) | Doc technique livrable |
| [docs/openapi.yaml](docs/openapi.yaml) | API OpenAPI |
| [TESTING.md](TESTING.md) | Tests |
| [SECURITY.md](SECURITY.md) | Sécurité (extensions, contenu, données) |
| [PERF.md](PERF.md) | Performance |
| [MAINTENANCE.md](MAINTENANCE.md) | Maintenance + monitoring Actuator / Kuma / Prometheus |
| [docs/presentation/](docs/presentation/) | Soutenance |

Page utilisateur : `/donnees` (infos simples sur les données).

## Tests

```bash
# Backend + JaCoCo (≥ 70 %)
cd backend && ./mvnw test
open target/site/jacoco/index.html

# Frontend unitaires
cd frontend && npm run test:unit

# E2E (back + front démarrés)
cd frontend && npx cypress run --e2e --config baseUrl=http://localhost:5173
```

## Scripts de déploiement / infra

- `docker-compose.yml` — PostgreSQL 16
- `scripts/setup-db.sh` — démarre la base avec `backend/.env`

## Licence

Projet pédagogique OpenClassrooms.
