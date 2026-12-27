# Gradle configuration speed plan

Written 27 December 2026. Parked in modulith-example for visibility; the changes apply to every repository with
the same `gradle.properties`: swissknife, pillar, modulith-example, element-service-example. Check examples and
backend-skeleton too before starting.

## Current state, verified 27 December 2026

All four repositories share the same relevant settings:

```properties
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.daemon=false
org.gradle.configuration-cache=true
org.gradle.configuration-cache.problems=warn
```

Configuration cache is already on. Two costs remain: the daemon is off, so every build starts a cold JVM, and
configuration-cache problems are warnings, so some task or plugin is not cache-compatible and the cache may be
discarded or reused unsoundly.

## Changes

### 1. Daemon on locally, off in CI and containers

- Remove `org.gradle.daemon=false` from `gradle.properties`, or set it to `true`.
- Where a build runs once with no next build (CI, Docker image builds), pass `--no-daemon` on the command line
  there instead. Check the Dockerfiles and any CI workflows before flipping the default, so container builds do
  not start paying daemon startup for nothing.
- Verify the Kotlin daemon settings in `org.gradle.jvmargs` still make sense with a warm Gradle daemon. Tune only
  if measurement says so.

### 2. Configuration-cache problems become failures

- Run a representative build in each repository and read the configuration-cache problems report
  (`build/reports/configuration-cache/`).
- Fix each problem at its source: usually a task reading `Project` state at execution time, or a plugin doing so.
  For own convention plugins, fix in gradle-plugins and bump. For third-party plugins, check for a fixed
  version; if none exists, record the problem and the workaround in the repository that has it.
- When a repository reports zero problems, set `org.gradle.configuration-cache.problems=fail` there.
- A repository that cannot reach zero keeps `warn`, with the remaining problems listed in its README or
  IMPROVEMENTS file, so the exception is visible rather than ambient.

### 3. Evaluate Isolated Projects

- Gradle's Isolated Projects configures projects in parallel instead of sequentially. Still incubating; needs
  build logic that does not reach across projects.
- Try `org.gradle.unsafe.isolated-projects=true` in swissknife first, the largest module graph. Fix or record
  each violation. Adopt only if configuration time measurably drops and no convention plugin needs contortions.
- If adopted, repeat per repository. If rejected, record why here or in the repository, so it is not retried
  blindly next year.

## Verification

- Measure before and after in each repository: cold build, then a second identical build, then a build after
  touching one module. Record the three numbers in the commit message or the pull description.
- A second identical build should reuse the configuration cache and report no problems.
- Full test suite green in each repository before its change is called done.

## Definition of done

- Daemon on by default locally; `--no-daemon` only where builds run once.
- `configuration-cache.problems=fail` in every repository that reaches zero problems; exceptions documented
  where they remain.
- Isolated Projects adopted with measured benefit, or rejected with the reason recorded.
- Before/after timings recorded per repository.
