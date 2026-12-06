---
marp: true
title: DataShare — Soutenance P3
description: Support de présentation — développement d'une solution de partage de fichiers
paginate: true
size: 16:9
theme: default
style: |
  section {
    font-family: "Helvetica Neue", Helvetica, Arial, sans-serif;
    color: #1a1a1a;
  }
  h1, h2 { color: #0f172a; }
  h1 { font-size: 1.8em; }
  h2 { font-size: 1.35em; }
  table { font-size: 0.78em; }
  code { background: #f1f5f9; padding: 0.1em 0.35em; }
  strong { color: #0b57d0; }
  footer { color: #64748b; font-size: 0.55em; }
  section.lead h1 { font-size: 2.2em; }
  section.compact p, section.compact li { font-size: 0.85em; }
  section.compact ul { margin: 0.25em 0; }
  img { max-height: 380px; display: block; margin: 0.4em auto; }
  .split {
    display: grid;
    grid-template-columns: 1.05fr 0.95fr;
    gap: 1.25rem;
    align-items: center;
    height: 100%;
  }
  .split .shot {
    margin: 0;
    text-align: center;
  }
  .split .shot img {
    max-height: 420px;
    width: auto;
    max-width: 100%;
    border: 1px solid #e2e8f0;
    border-radius: 12px;
    box-shadow: 0 8px 24px rgba(15, 23, 42, 0.12);
  }
  .split .caption {
    font-size: 0.55em;
    color: #64748b;
    margin-top: 0.35em;
  }
---

<!-- _class: lead -->
<!-- _paginate: false -->

# DataShare

### Partage de fichiers simple, avec ou sans compte

**Soutenance P3** — Mission : piloter le développement d’une solution informatique

Amine Youssfi · OpenClassrooms  
https://github.com/am-you/P3_DataShare

---

## Contexte fonctionnel

**Problème :** envoyer un fichier rapidement, sans friction, tout en permettant un suivi pour les utilisateurs inscrits.

**Solution DataShare :**
- Lien public de téléchargement
- Compte optionnel → historique, tags, gestion
- Expiration automatique + purge

**Rôle :** développer et piloter la solution de bout en bout (conception → code → tests → doc → démo).

---

## Périmètre — User Stories

| MVP | Options livrées |
|-----|-----------------|
| **US01** Upload connecté | **US07** Upload anonyme |
| **US02** Téléchargement lien | **US08** Tags |
| **US03** Inscription | **US09** Mot de passe fichier |
| **US04** Connexion JWT | **US10** Purge quotidienne |
| **US05** Historique | |
| **US06** Suppression | |

→ Produit **complet US01–US10** prêt pour démonstration.

---

## Choix technologiques (justifiés)

| Couche | Choix | Pourquoi |
|--------|-------|----------|
| Backend | Spring Boot 4 / Java 21 | Maîtrise P2, JWT, multipart, streaming |
| Frontend | Vue 3 + Vite + TS | Léger, perf, composants clairs |
| BDD | PostgreSQL 16 + Flyway | Relationnel, schéma versionné |
| Auth | JWT HS256 + BCrypt | API sans état, mots de passe hashés |
| Fichiers | Disque local + `StorageService` | Démo simple, évolutif vers S3 |
| Qualité | JUnit, JaCoCo, Cypress, k6… | Seuils OC (≥ 70 % couverture) |

Alternatives écartées : Angular (plus lourd), Mongo (moins adapté), OAuth (hors MVP).

---

## Architecture

```
Navigateur (Vue)
    │  JSON / multipart + Bearer JWT
    ▼
Spring Security (filtre JWT)
    ▼
Controllers → Services → Repositories
    │              │
    ▼              ▼
 PostgreSQL     Disque local
 (users, files,   (storage_key)
  file_tags)
         ▲
   Cron purge US10 (03:00)
```

Découpage **controller / service / repository** · DTO exposés, pas d’entités JPA.

---

## Modèle de données (essentiel)

- **User** : email unique, `password_hash`, dates
- **File** : nom, mime, taille, `storage_key`, `download_token`, `password_hash?`, `expires_at`, `owner_id?`, `purged_at?`
- **file_tags** : labels (max 30), uniques par fichier

**Règles clés :**
- `owner_id` **nullable** → upload anonyme (US07)
- Expiration ≤ 7 jours (contrainte SQL)
- Token de téléchargement unique

Détail : `docs/conception.md` + `V1__init.sql`

---

## Sécurité & gestion des accès

- Mots de passe comptes & fichiers : **BCrypt**
- Session API : **JWT** (secret dans `.env`, hors git)
- Upload : taille max **1 Go**, extensions dangereuses refusées (415)
- Download protégé : mdp dans le **corps POST**, jamais dans l’URL
- Suppression d’autrui → **404** (pas de fuite d’existence)
- XSS : échappement Vue (`{{ }}`, pas de `v-html`) — CSP non ajoutée (MVP)

→ Voir `SECURITY.md` + `docs/npm-audit.txt`

---

## Démo — Authentification

**US03 / US04**

1. Créer un compte (mdp ≥ 8)
2. Doublon email → conflit
3. Mauvais mdp → refus
4. Login OK → JWT → accès `/files`

*Basculer sur l’application live pour la démo.*

---

## Démo — Partage & téléchargement

**US07 → US02 → US01 / US08 / US09**

1. Accueil → upload **sans compte** (pas de redirect login)
2. Ouvrir le lien `/d/{token}`
3. Connecté : upload + **tags** + **mot de passe fichier**
4. Download : mauvais mdp → 401 ; bon mdp → fichier

---

## Démo — Historique, erreurs, expiration

**US05 / US06 / US10 + cas d’échec**

- `/files` : filtres statut + tag
- Suppression + confirmation → lien mort (404)
- Erreurs : fichier vide, `.exe` (415), token invalide
- Fichier expiré → **410** ; purge planifiée (cron)

---

<!-- _class: compact -->

## UX & responsive

<div class="split">
<div>

Passage **mobile** pour le partage de lien (téléphone / DevTools).

- Breakpoint ~**640px**
- Nav empilée, CTA pleine largeur
- Modal upload adaptée (bas d’écran)
- Même parcours anonyme lisible sur petit écran

*Captures locales : `docs/screenshots/`*

</div>
<div class="shot">

![Accueil mobile DataShare](../screenshots/02-home-mobile.png)

<p class="caption">Accueil · ~390px</p>

</div>
</div>

---

## Qualité — tests & preuves

| Indicateur | Résultat |
|------------|----------|
| JaCoCo (instructions) | **~94 %** (≥ 70 %) |
| Tests back | JUnit + Mockito + Testcontainers |
| E2E | Cypress (`mvp.cy.ts`) |
| Perf API | k6 health — p95 ~13 ms |
| Front Lighthouse | Performance **100** (desktop) |
| npm audit runtime | **0** vulnérabilité |

Preuves : `docs/jacoco-coverage.png`, `docs/k6-…`, `docs/lighthouse-…`, `docs/npm-audit.txt`

---

## Documentation & installation

**Doc technique**
- `docs/conception.md` — archi & choix
- `docs/openapi.yaml` — API
- `TESTING` / `SECURITY` / `PERF` / `MAINTENANCE.md`

**Lancer en local**
```bash
./scripts/setup-db.sh
cd backend && ./mvnw spring-boot:run
cd frontend && npm run dev
```
→ Front `:5173` · API `:8080`

---

<!-- _class: compact -->

## L’IA au service de l’US05 : Historique des fichiers

**Ce que j’ai délégué au copilote**
- Squelette back : `FileController.list` → `FileService.listMine` → `FileSummary`
- Filtrage `GET /api/files?status=all|active|expired&tag=…`
- Vue `FilesView.vue` (filtres Tous / Actifs / Expiré + tag)
- Génération des tests

**Ce que j’ai piloté et revu**
- Prompts cadrés par la spec US05 et les maquettes Figma
- JWT obligatoire + isolation : chaque user ne voit que **ses** fichiers
- Périmètre : uploads anonymes exclus · suppression → **US06**
- Corrections du code généré (ex. statut expiré, cas limites)

**Résultat :** gain de temps — endpoint livré, testé et documenté (OpenAPI)

---

<!-- _class: compact -->

## Limites, suite & questions

**Assumé pour le MVP (volontairement)**
- Accessibilité partielle · pas de CSP / rate limit
- **Trivy** : non fait — `npm audit` + décisions `SECURITY.md` suffisent pour le rendu ; Trivy = piste si le jury exige un scan d’image Docker
- **Vitest enrichi** : non priorisé — couverture exigée surtout **backend ≥ 70 %** (JaCoCo ~94 %) + Cypress E2E ; Vitest starter présent, à enrichir en suite

**Pistes**
- Durcissement prod · S3 / OAuth · Vitest UI · Trivy

### Merci — questions ?

https://github.com/am-you/P3_DataShare
