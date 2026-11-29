# TESTING.md — DataShare

## Objectif

Couvrir le MVP (US01–US06) et les options livrées (US07–US10) avec :

- tests unitaires backend (JUnit 5 + Mockito)
- un test de contexte Spring + Testcontainers (PostgreSQL 16)
- tests unitaires front (Vitest)
- scénarios E2E Cypress (au moins 2–3 critiques)

**Seuil de couverture backend cible : 70 %** (JaCoCo). Joindre une capture du rapport `target/site/jacoco/index.html` au rendu.

## Critères d’acceptation (résumé)

| US | Critère testé |
|----|----------------|
| US03 | Inscription refuse un email déjà pris |
| US04 | Login refuse un mauvais mot de passe ; succès → JWT |
| US01 | Upload connecté refuse fichier vide / extension interdite |
| US07 | Upload anonyme sans propriétaire |
| US08 | Tags refusés en anonyme ; acceptés connecté |
| US02 | (E2E / manuel) page `/d/:token` |
| US05–US06 | (E2E / manuel) historique + suppression avec confirmation |

## Exécution

### Backend

```bash
cd backend
# Docker Desktop requis (Testcontainers)
./mvnw test
./mvnw test jacoco:report
open target/site/jacoco/index.html   # macOS
```

### Frontend — unitaires

```bash
cd frontend
npm test
# ou : npm run test:unit
```

### Frontend — E2E (Cypress)

Back + front doivent tourner (ou preview) :

```bash
# terminal 1
cd backend && ./mvnw spring-boot:run

# terminal 2
cd frontend && npm run dev
# adapter cypress.config baseUrl si besoin (5173 en dev)

cd frontend && npx cypress run --e2e --config baseUrl=http://localhost:5173
```

Ou le script projet :

```bash
cd frontend && npm run test:e2e:dev
```

## Scénarios E2E critiques

1. Accueil affiche le titre et le CTA d’upload anonyme  
2. Navigation vers inscription / connexion  
3. Page téléchargement `/d/:token` affiche un état d’erreur pour un token invalide  

## Capture de couverture

Dernière mesure (unit + `DatashareBackendApplicationTests`) : **~94–95 %** instructions (JaCoCo UI **94 %**, 87 missed / 1735), branches **83 %** — seuil ≥ 70 % OK.

```bash
cd backend && ./mvnw test
# rapport : target/site/jacoco/index.html
```

Capture : [`docs/jacoco-coverage.png`](docs/jacoco-coverage.png)