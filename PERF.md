# PERF.md — DataShare

## Objectif

Mesurer des endpoints API utiles (pas seulement le health) et garder un budget front raisonnable.

## Backend — k6

| Script | Cible | Charge | Preuve |
|--------|--------|--------|--------|
| `docs/k6-health.js` | `GET /actuator/health` | 10 VU × 30 s | `docs/k6-health-summary.txt` — p95 **12,8 ms** |
| `docs/k6-files.js` | `GET /api/files` (JWT) | 10 VU × 30 s | `docs/k6-files-summary.txt` — p95 **26 ms** |
| `docs/k6-upload.js` | `POST /api/files` (anonyme) | 5 VU × 20 s | `docs/k6-upload-summary.txt` — p95 **18 ms** |

### Exécution

```bash
# API + Postgres démarrés
k6 run docs/k6-health.js
k6 run docs/k6-files.js
k6 run docs/k6-upload.js
```

Seuils locaux : health/files p95 < 1 s ; upload petit fichier p95 < 2 s ; erreurs < 1–5 %.

### Lecture

- Health = machine / JVM OK  
- `/api/files` = Postgres + auth  
- Upload = multipart + écriture disque  

## Front

| Métrique | Budget | Mesure |
|----------|--------|--------|
| Bundle JS (gzip) | < ~300 Ko | ~70 Ko |
| Lighthouse Perf (desktop) | ≥ 80 | **100** — `docs/lighthouse-summary.txt` |
| Lighthouse a11y (desktop) | — | **100** accueil, connexion, inscription — `docs/lighthouse-a11y-summary.txt` |
| axe (13 états d’écran, fenêtres comprises) | 0 violation | **0** — `docs/lighthouse-a11y-summary.txt` |

```bash
cd frontend && npm run build && npm run preview
# Lighthouse sur http://localhost:4173
```

## Notes

Le téléchargement streame le fichier (`StorageService.open`) — pas tout en mémoire.
