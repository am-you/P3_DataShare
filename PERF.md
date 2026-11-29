# PERF.md — DataShare

## Objectif

Mesurer un endpoint critique côté API et fixer un budget front raisonnable pour le MVP.

## Backend — k6 sur un endpoint critique

Endpoint retenu : **`GET /actuator/health`** (disponibilité) et, en démo connectée, **`GET /api/files`** (JWT).

### Script exemple (`docs/k6-health.js`)

```javascript
import http from 'k6/http'
import { check, sleep } from 'k6'

export const options = {
  vus: 10,
  duration: '30s',
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01'],
  },
}

export default function () {
  const res = http.get('http://localhost:8080/actuator/health')
  check(res, { 'status 200': (r) => r.status === 200 })
  sleep(0.5)
}
```

### Exécution

```bash
k6 run docs/k6-health.js
```

### Interprétation

- **p95 < 500 ms** sur health en local = machine / JVM OK pour la démo.  
- Sur `GET /api/files`, la latence dépend de Postgres et du volume de fichiers ; viser p95 < 1 s en local avec peu de données.  
- Si les seuils cassent : vérifier Docker Postgres, charge CPU, logs Spring.

Joindre une capture ou le résumé k6 dans `docs/`.

### Résultat daté (`docs/k6-health-summary.txt`)

- 10 VUs × 30 s sur `GET /actuator/health`  
- **590/590 checks 200**, erreurs HTTP **0 %**  
- **p95 = 12,81 ms** (seuil `< 500 ms` OK)

## Front — budget de performance

| Métrique | Budget MVP | Mesure datée |
|----------|------------|--------------|
| Bundle JS principal (gzip) | < ~300 Ko idéalement | **65,7 Ko** (`index-*.js`) |
| Lighthouse Performance (desktop) | ≥ 80 indicatif | **100** — `docs/lighthouse-summary.txt` + HTML |
| LCP / page accueil | < 2,5 s en local | **330 ms** |

```bash
cd frontend
npm run build
npm run preview
# puis Lighthouse sur http://localhost:4173
```

## Métriques suivies

- Temps de réponse API (k6 / Actuator metrics)  
- Taille max upload (contrainte métier 1 Go — hors perf interactive)  
- Taille des assets front après build  

## Notes

Le streaming de téléchargement (`POST /api/download/{token}`) doit rester en flux (pas charger tout le fichier en mémoire) — déjà le cas via `StorageService.open`.