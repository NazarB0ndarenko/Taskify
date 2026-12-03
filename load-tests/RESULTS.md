# Results: project statistics with and without the Redis cache

Measured on 2026-12-03 with `project-statistics.jmx` (see [README.md](README.md)).

## Setup

- **Machine:** one laptop running everything: Intel Core i3-1115G4 (2 cores / 4 threads), 11.7 GB RAM, Windows 11.
  JMeter, the backend (`mvn spring-boot:run`, JDK 21, `-Xmx1g`), PostgreSQL 15 and Redis 7 (Docker) all
  shared the same 4 hardware threads.
- **Load:** 50 reader threads with no think time, 10 s ramp-up, 60 s per run. One JWT (emma.brown) for all threads.
- **Cache on:** the default configuration (Redis, 5 min TTL). Redis was emptied before each run.
  **Cache off:** the same build started with `--spring.cache.type=none`.
- Each backend mode got a 20 s warm-up run first, which is not counted.
- **Projects:** *small* is seed project 1 (12 tasks, 5 members). *Large* is project 14 from
  `large-project.sql` (2000 tasks, 18 members, 2666 assignments, 2000 label links, 19 KB response).
- **Writes:** in the *large + writes* runs, one writer toggled task 68 between DONE and IN_PROGRESS,
  aiming for one request a second. Every write evicts the cached statistics.

## Numbers

| Scenario | Cache | Req/s | Avg ms | p50 ms | p95 ms | p99 ms | Max ms | Errors |
|---|---|---|---|---|---|---|---|---|
| Small project | on | **204.9** | 224 | 196 | 435 | 708 | 1201 | 0% |
| Small project | off | 110.3 | 415 | 396 | 755 | 905 | 1248 | 0% |
| Large project | on | **167.8** | 273 | 258 | 456 | 598 | 928 | 0% |
| Large project | off | 10.2 | 4383 | 4348 | 7173 | 8069 | 9796 | 0% |
| Large + 1 write/s | on | **35.3** | 1260 | 1157 | 2522 | 3877 | 6033 | 0% |
| Large + 1 write/s | off | 10.4 | 4302 | 4111 | 6061 | 6753 | 7727 | 0% |

Writes completed in the *large + writes* runs: 44 (cache on) and 18 (cache off) of the intended ~60. The writer
was slowed down by the overloaded server, so the cache-on run actually had more evictions.

## What it shows

- **The bigger the project, the more the cache helps.** Throughput went up 1.9x for the 12-task project and
  16x for the 2000-task one, and p95 latency fell from 7.2 s to 0.46 s. Without the cache every request loads
  all tasks with their assignees, members, users and labels and aggregates them. With the cache that happens
  about once per 5 minutes.
- **The cached ceiling (~170-200 req/s) isn't Redis.** Each request still runs the JWT filter's user lookup
  and the project and membership checks against PostgreSQL, then serializes the response. All of that ran on
  4 hardware threads shared with JMeter, PostgreSQL and Redis. On separate machines all figures would be
  higher.
- **Frequent writes reduce the benefit (16x down to 3.4x).** After each eviction, every reader that arrives
  before the new value is stored misses the cache and recomputes the statistics at the same time (a "cache
  stampede"). One write per second on one project is far more than real use, but it is the weak spot.
  `@Cacheable(sync = true)` would let one request per backend instance recompute while the others wait for
  its result.
- **No errors in any run**, including cache-off runs where requests took up to 10 s.

The HTML dashboards and raw `.jtl` files are written to `load-tests/results/<run>/`, which is not committed.
