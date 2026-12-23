---
marp: true
paginate: true
title: DataShare — Soutenance P3
description: OpenClassrooms P3
theme: default
style: |
  section { font-size: 28px; }
  h1 { font-size: 42px; }
  h2 { font-size: 34px; }
  ul, ol { line-height: 1.35; }
---

# DataShare
### P3 OpenClassrooms — Amine Youssfi

Partager un fichier, avec ou sans compte

https://github.com/am-you/P3_DataShare

---

# Problème

- Envoyer un fichier vite
- Lien simple à partager
- Option : historique si on a un compte

---

# Périmètre

**MVP** US01–US06  
Upload · download · auth · historique · suppression

**Options** US07–US10  
Anonyme · tags · mdp fichier · purge

**En plus**  
Export et suppression de compte · page `/donnees`

---

# Stack

- Back : Spring Boot 4 / Java 21 · JWT · Flyway
- Front : Vue 3 + Vite + TypeScript
- BDD : PostgreSQL 16
- Fichiers : disque local

---

# Architecture

```
Navigateur (Vue)
      │  JWT / multipart
      ▼
Spring API
      ├─ PostgreSQL
      └─ Disque (storage_key)
```

---

# Démo — Auth

- US03 Inscription
- US04 Login (échec + succès)

---

# Démo — Anonyme

- US07 Upload sans compte
- US02 Téléchargement via lien

---

# Démo — Connecté

- US01 Upload
- US08 Tags
- US09 Mot de passe fichier
- US02 avec mdp

---

# Démo — Gestion

- US05 Historique (Tous / Actifs / Expiré)
- US06 Suppression fichier
- Supprimer mon compte

---

# Sécurité (simple)

- BCrypt · JWT · secret hors git
- JWT dans le navigateur (effacé à la fermeture d’onglet)
- Extensions dangereuses + double extension
- Contrôle contenu (magic bytes) — **pas un antivirus**
- Suppression d’autrui → 404
- Page `/donnees` : base légale, durée, export, suppression
- Type MIME stocké : `application/octet-stream`

→ `SECURITY.md`

---

# Tests & qualité

- JaCoCo **93 %** (2621/2811, ≥ 70 % ; échec sous 70 %)
- JUnit **61** tests · Vitest accueil + `/donnees`
- Cypress **8/8** (2026-12-23)
- k6 : health + `/api/files` + upload
- Health Actuator : API + BDD
- Lighthouse Perf 100 · a11y 100 (accueil, login, inscription) · npm audit **0**

---

# Limites & pistes

**Limites**  
pas de piège de focus dans la modale · pas de CSP / rate limit · pas d’antivirus · Trivy non fait (pas d’image Docker de l’API)

**Pistes**  
antivirus à l’upload · S3 · OAuth · CSP / rate limit · Trivy · Vitest

---

# Merci

Questions ?

GitHub · doc technique · `/donnees`
