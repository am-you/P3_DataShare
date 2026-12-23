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
3. Lancer `./mvnw test` et `npm run test:unit` / Cypress smoke  
4. Relire `npm audit` / notes de release  
5. Commit conventional : `chore(deps): …`

### Risques principaux

- `npm audit fix --force` peut casser le build  
- Spring Boot 3→4 / 4.x minors : changes Security & observabilité  
- Testcontainers nécessite Docker  

## Purge & stockage

- Cron US10 : tous les jours à 03:00 — fichiers expirés retirés du disque. Compte : `purged_at` renseigné. Anonyme : ligne supprimée  
- Répertoire : `STORAGE_PATH` (défaut `./data/uploads`) — sauvegarder si besoin avant wipe Docker  
- Suppression de compte (`DELETE /api/account`) : efface les fichiers disque du user puis le user en base  

## Health

`GET /actuator/health` indique si l’API et PostgreSQL répondent.  
`GET /actuator/metrics` liste les compteurs de l’application.

Une stack Grafana / Prometheus n’est pas livrée. C’est une piste à expliquer à l’oral.

En prod réelle : restreindre `/actuator/**` (voir aussi « Configuration sensible »).

## Configuration sensible

- Ne jamais committer `backend/.env`  
- Rotation JWT_SECRET = invalidation de toutes les sessions (JWT en sessionStorage navigateur)  
- En prod réelle : `management.endpoint.health.show-details: when_authorized` (aujourd’hui `always` pour la démo locale)  

## Conventional commits (plus)

Exemples déjà utilisés : `feat:`, `docs:`, `build:`, `chore:`.