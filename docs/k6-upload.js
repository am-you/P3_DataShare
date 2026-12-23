import http from 'k6/http'
import { check, sleep } from 'k6'

/**
 * Charge sur POST /api/files (upload anonyme, petit fichier texte).
 * Prérequis : API :8080 + Postgres.
 *
 *   k6 run docs/k6-upload.js
 */
export const options = {
  vus: 5,
  duration: '20s',
  thresholds: {
    http_req_duration: ['p(95)<2000'],
    http_req_failed: ['rate<0.05'],
  },
}

const BASE = __ENV.BASE_URL || 'http://localhost:8080'

export default function () {
  const payload = {
    file: http.file('hello k6 datashare\n', 'note.txt', 'text/plain'),
    expirationDays: '7',
  }

  const res = http.post(`${BASE}/api/files`, payload)
  check(res, {
    'upload 201': (r) => r.status === 201,
    'has downloadUrl': (r) => {
      try {
        return !!r.json('downloadUrl')
      } catch {
        return false
      }
    },
  })
  sleep(0.8)
}
