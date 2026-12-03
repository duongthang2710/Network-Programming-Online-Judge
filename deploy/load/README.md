# Phase 8 load and soak checks

The primary production gate models the expected deployment: 5–10 active users behind one
public IP. It logs each virtual user in once, then browses the catalog and question details.
Credentials are read only from environment variables and must never be committed.

```bash
STUDENT_CODE='ACTIVE_TEST_USER' PASSWORD='...' \
  k6 run -e BASE_URL=https://judge.example.edu.vn -e VUS=10 -e DURATION=10m \
  deploy/load/k6.js
```

Default thresholds are: error rate below 1%, p95 below 750 ms, p99 below 1.5 s, check
success above 99%, and no HTTP 429. The default five-second pacing keeps ten users below
the shared-IP API limit. Increase `RATE_LIMIT_API_PER_MINUTE` explicitly for a faster stress
test; do not weaken the normal production value just to make a benchmark pass.

For a soak run, use `DURATION=2h VUS=10`. A 50–100 VU run is an optional capacity probe,
not the release gate for the current 5–10-user deployment. During a soak run, watch
`/actuator/prometheus`, container memory, PostgreSQL connections, disk usage, 5xx responses,
and `npoj_judge_verdicts_total`.
