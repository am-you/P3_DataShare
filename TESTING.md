# TESTING.md — DataShare

## Objectif

Couvrir US01–US10 avec :

- tests unitaires backend (JUnit 5 + Mockito)
- un test de contexte Spring + Testcontainers (PostgreSQL 16)
- tests unitaires front (Vitest : accueil + page `/donnees`)
- E2E Cypress (2–3 scénarios critiques)

**Seuil couverture backend : 70 %** (JaCoCo). `./mvnw test` échoue si le ratio d’instructions passe sous 70 %. Capture : `docs/jacoco-coverage.png`.

## Critères (résumé)

| US / sujet | Critère |
|----|---------|
| US03 | Inscription refuse un email déjà pris |
| US04 | Mauvais mdp → erreur ; succès → JWT (+ email) |
| US01 | Fichier vide / extension interdite / contenu dangereux → refus |
| Double extension | Ex. `doc.pdf.exe` → 415 |
| Contenu | Ex. octets MZ nommés `.pdf` → 415 |
| US07 | Upload anonyme sans propriétaire |
| US08 | Tags refusés en anonyme ; OK connecté |
| Compte | `GET /api/account` exporte email + métadonnées ; `DELETE` efface user + fichiers |
| US02 | Page `/d/:token` (E2E / manuel) |
| US05–US06 | Historique + suppression (E2E / manuel) |

## Exécution

### Backend

```bash
cd backend
./mvnw test
./mvnw test jacoco:report
open target/site/jacoco/index.html   # macOS
```

### Frontend — unitaires

```bash
cd frontend
npm run test:unit
```

Note : Vitest couvre l’accueil et `/donnees`. Priorité : JaCoCo back + Cypress.

### Frontend — E2E

```bash
# back + front démarrés
cd frontend && npx cypress run --e2e --config baseUrl=http://localhost:5173
```

## Scénarios E2E

### Titre (`cypress/e2e/example.cy.ts`)

1. Accueil affiche le titre  

### Smoke (`cypress/e2e/mvp.cy.ts`)

2. Accueil + CTA upload anonyme  
3. Se connecter → Créer un compte → retour login  
4. `/d/:token` invalide → erreur  

### Métier (`cypress/e2e/parcours.cy.ts`)

5. Inscription → Mon espace  
6. Login mauvais mdp → message d’erreur  
7. Upload anonyme + mdp fichier → téléchargement protégé  
8. Upload `.exe` → refus  

```bash
# back :8080 + front :5173
cd frontend
npx cypress run --e2e --config baseUrl=http://localhost:5173
```

Dernière run locale (2026-12-23) : **8/8** OK.

## Couverture

Dernière mesure (2026-12-23) : **93 %** instructions JaCoCo (2621/2811, ≥ 70 % OK). 61 tests, 0 échec. `./mvnw test` échoue sous 70 %. Capture : `docs/jacoco-coverage.png`.

## Clone / secrets

`./mvnw test` n’a pas besoin de `backend/.env`. Le test de contexte active le profil `test` et lit `backend/src/test/resources/application-test.yml` : secret JWT factice et mot de passe BDD factice. Testcontainers fournit la vraie base Postgres.

`backend/.env` reste obligatoire pour **lancer** l’API (`./mvnw spring-boot:run`). Partir de `.env.example`.
