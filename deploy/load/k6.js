import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const BASE_URL = (__ENV.BASE_URL || 'http://127.0.0.1:8080').replace(/\/$/, '');
const STUDENT_CODE = __ENV.STUDENT_CODE;
const PASSWORD = __ENV.PASSWORD;
const PACE_SECONDS = Number(__ENV.PACE_SECONDS || 5);
const rateLimited = new Rate('rate_limited');

export const options = {
  vus: Number(__ENV.VUS || 10),
  duration: __ENV.DURATION || '2m',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<750', 'p(99)<1500'],
    checks: ['rate>0.99'],
    rate_limited: ['rate==0'],
  },
  tags: { suite: 'phase8-primary' },
};

let authenticated = false;

export function setup() {
  if (!STUDENT_CODE || !PASSWORD) {
    throw new Error('STUDENT_CODE and PASSWORD must be supplied through environment variables');
  }
  const health = http.get(`${BASE_URL}/actuator/health/readiness`);
  check(health, { 'readiness is UP': (response) => response.status === 200 });
}

export default function () {
  if (!authenticated) {
    const login = http.post(
      `${BASE_URL}/api/v1/auth/login`,
      JSON.stringify({ studentCode: STUDENT_CODE, password: PASSWORD }),
      { headers: { 'Content-Type': 'application/json' }, tags: { endpoint: 'login' } },
    );
    authenticated = check(login, { 'login succeeds': (response) => response.status === 200 });
    rateLimited.add(login.status === 429);
    if (!authenticated) {
      sleep(PACE_SECONDS);
      return;
    }
  }

  const catalog = http.get(`${BASE_URL}/api/v1/questions?page=0&size=20`, {
    tags: { endpoint: 'catalog' },
  });
  rateLimited.add(catalog.status === 429);
  const catalogOk = check(catalog, {
    'catalog succeeds': (response) => response.status === 200,
    'catalog returns questions': (response) => {
      try {
        return response.json('content').length > 0;
      } catch (_) {
        return false;
      }
    },
  });

  if (catalogOk) {
    const questions = catalog.json('content');
    const selected = questions[(__ITER + __VU) % questions.length];
    const detail = http.get(`${BASE_URL}/api/v1/questions/${encodeURIComponent(selected.alias)}`, {
      tags: { endpoint: 'question-detail' },
    });
    rateLimited.add(detail.status === 429);
    check(detail, { 'question detail succeeds': (response) => response.status === 200 });
  }

  sleep(PACE_SECONDS);
}
