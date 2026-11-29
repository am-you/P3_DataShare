# SECURITY.md — DataShare

## Périmètre

Scan basique des dépendances front (npm) et revue des choix de sécurité du MVP.

## Scan npm

```bash
cd frontend
npm audit --omit=dev
npm audit
```

### Analyse succincte

- Traiter en priorité les **critical / high** qui touchent le runtime navigateur.  
- `npm audit fix` sans `--force` en premier ; `--force` seulement après lecture des breaking changes.  
- Re-scanner après chaque montée de version majeure.

### Résultat daté (`docs/npm-audit.txt`)

- **Runtime (`--omit=dev`) : 0 vulnérabilité.**  
- Après `npm audit fix` : 5 moderate restantes, toutes en chaîne **dev** (`@vue/test-utils` → `js-beautify` → `glob`/`minimatch`).  
- `npm audit fix --force` non appliqué (downgrade breaking de `@vue/test-utils`). Acceptable pour le MVP : hors bundle prod.

## Décisions de sécurité (MVP)

| Sujet | Choix | Pourquoi |
|-------|--------|----------|
| Mots de passe comptes | BCrypt | US03 — hash + sel, pas de clair |
| Mots de passe fichiers | BCrypt, jamais renvoyé | US09 |
| Session API | JWT HS256, secret via `.env` | US04 ; secret hors git |
| Upload | Taille max 1 Go, extensions dangereuses refusées | US01 |
| Stockage | Nom aléatoire (`storage_key`), pas le nom d’origine | limite path traversal / enumeration |
| Suppression d’autrui | HTTP 404 | ne pas confirmer l’existence |
| Mot de passe download | Corps POST, pas l’URL | évite logs / historique navigateur |
| Secrets | `backend/.env` gitignored | `.env.example` seulement |
| Actuator | health/info/metrics en local | à restreindre hors localhost en prod |
| Postgres | port publié ; préférer `127.0.0.1` en durcissement | réduit l’exposition LAN |

## Non-objectifs MVP

- Confirmation email, reset password, OAuth2  
- Scan antivirus des binaires uploadés  
- WAF / rate limiting (à prévoir en durcissement)

## Actions recommandées avant soutenance

1. `npm audit` + corriger le possible sans casser le build  
2. Vérifier que `.env` n’est pas dans git (`git status`)  
3. JWT_SECRET ≥ 32 caractères aléatoires  
4. Ne pas exposer Actuator ni Postgres hors machine de démo