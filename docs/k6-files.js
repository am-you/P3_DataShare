import http from 'k6/http'
import { check, sleep } from 'k6'

/**
 * Charge sur GET /api/files (JWT).
 * Prérequis : API :8080 + Postgres.
 *
 *   k6 run docs/k6-files.js
 */
export const options = {
  vus: 10,
  duration: '30s',
  thresholds: {
    http_req_duration: ['p(95)<1000'],
    http_req_failed: ['rate<0.01'],
  },
}

const BASE = __ENV.BASE_URL || 'http://localhost:8080'

export function setup() {
  const email = `k6_files_${Date.now()}@example.com`
  const password = 'password1'
  const headers = { 'Content-Type': 'application/json' }

  const reg = http.post(
    `${BASE}/api/auth/register`,
    JSON.stringify({ email, password }),
    { headers },
  )
  check(reg, { 'register 201': (r) => r.status === 201 })

  const login = http.post(
    `${BASE}/api/auth/login`,
    JSON.stringify({ email, password }),
    { headers },
  )
  check(login, { 'login 200': (r) => r.status === 200 })
  const body = login.json()
  return { token: body.token }
}

export default function (data) {
  const res = http.get(`${BASE}/api/files?status=all`, {
    headers: { Authorization: `Bearer ${data.token}` },
  })
  check(res, { 'files 200': (r) => r.status === 200 })
  sleep(0.5)
}
