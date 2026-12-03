# Load tests: project statistics with and without the Redis cache

`project-statistics.jmx` is a JMeter 5.6 plan for `GET /api/v1/projects/{id}/statistics`:

1. **Log in** (setUp group): `POST /api/v1/login` once and share the JWT.
2. **Readers**: `threads` users request the statistics in a loop, with no think time, for `duration` seconds.
3. **Writers** (optional, off by default): `writers` users toggle a task between DONE and IN_PROGRESS
   at `writesPerMinute` each. Every write evicts the project's cached statistics.

| Property | Default | Meaning |
|---|---|---|
| `host`, `port` | `localhost`, `8080` | backend address |
| `email`, `password` | `emma.brown@example.com`, `Password123!` | a member of the project (owner or manager if writers are used) |
| `projectId` | `1` | project whose statistics are requested |
| `threads`, `rampup`, `duration` | `50`, `10`, `60` | reader users, ramp-up and test length in seconds |
| `writers`, `writeTaskId`, `writesPerMinute` | `0`, `0`, `60` | writer users, the task they change, writes per minute per writer |

## Running

```bash
docker compose up -d
# optional: a project with 2000 tasks (prints its id and first task id)
docker compose exec -T postgres_db psql -U Admin -d task-manager -v tasks=2000 < load-tests/large-project.sql

# backend with the cache (default)
cd backend && mvn spring-boot:run
# backend without the cache: @Cacheable becomes a no-op
cd backend && mvn spring-boot:run -Dspring-boot.run.arguments=--spring.cache.type=none

# one scenario, non-GUI; writes load-tests/results/<name>/ with an HTML dashboard
JMETER=/path/to/apache-jmeter-5.6.3/bin/jmeter load-tests/run.sh cache-on-large -JprojectId=14

# remove the large project afterwards
docker compose exec -T postgres_db psql -U Admin -d task-manager < load-tests/cleanup-large-project.sql
```

`results/` is git-ignored. The measured numbers are in [RESULTS.md](RESULTS.md).
