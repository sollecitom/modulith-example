# Gradle configuration speed plan

## Where things stand, 28 December 2026, 03:26 GMT

Status: steps 1 and 2 done in swissknife, pillar, modulith-example, element-service-example and examples; step 3
evaluated and rejected. backend-skeleton does not exist. All commits are local, not pushed. Nothing is running.

| Step | Status |
|---|---|
| 1. Daemon on locally | Done in the five repositories; `--no-daemon` belongs nowhere (no build runs once) |
| 2. Configuration-cache problems fail | Done: zero problems in the five, `problems=fail` set; exceptions below |
| 3. Isolated Projects | Rejected, reasons below |

### Timings

`./gradlew build`, old behaviour (`--no-daemon`, identical to `org.gradle.daemon=false`) against new, interleaved in
3 rounds under the same load, medians. Cold: configuration-cache entry deleted. Touch: a private, non-ABI function
added to one source file, then restored, then an untimed settling build. The machine was shared and loaded
(load average 8 to 25 on 11 cores), so absolute numbers move; the ratios held across reruns.

| Repository | Cold, old → new | Second identical build | After touching one module |
|---|---|---|---|
| swissknife | 13.12s → 4.99s | 4.93s → 1.39s | 8.68s → 3.05s |
| pillar | 8.97s → 2.16s | 4.16s → 0.77s | 7.04s → 1.72s |
| modulith-example | 10.05s → 2.44s | 4.23s → 0.78s | 6.80s → 1.52s |
| element-service-example | 13.00s → 3.70s | 4.69s → 0.87s | 8.66s → 2.02s |
| examples | 5.56s → 0.96s | 3.10s → 0.55s | 7.30s → 1.99s |

The new cold numbers run on a daemon already started; the first build after a daemon starts costs about what the
old cold build did (swissknife, one sample: 24.6s against 20.1s). In swissknife, configuring the projects takes
7.1s in a fresh JVM and 1.3s in a warm daemon. The swissknife and pillar commit messages carry an earlier run
without the settling build; its ratios agree within noise.

### Decisions

1. **Daemon on, by removing `org.gradle.daemon=false`** (on is Gradle's default). No repository has CI workflows
   or Dockerfiles; images are built by Jib inside the Gradle build. Every scripted build (`just build`, `publish`,
   `verify-service-images.sh`, the license and SBOM scripts) runs as one of many Gradle invocations in an
   interactive workflow, so none runs once and `--no-daemon` is passed nowhere.
2. **File-system watching off (`org.gradle.vfs.watch=false`).** With the daemon on, a warm daemon reported
   `compileKotlin UP-TO-DATE` for a module whose source had just been edited: one of two edit-then-build runs was
   stale, and a 3-second pause before the build made it recompile, so the edit raced the file-system events.
   Agents and `just build` (which rewrites the catalog, then builds) edit and build within milliseconds. Watching
   off showed no measurable cost (swissknife, 5 interleaved rounds: median 2.74s off, 2.76s on). With the daemon
   off, watching never applied, so this keeps the old soundness; it also matches the rule that a gate reads its
   inputs fresh.
3. **Kotlin settings unchanged.** `kotlin.compiler.execution.strategy=in-process` suits a warm daemon: the compiler
   stays JIT-warm inside one JVM instead of a second one. The `-Dkotlin.daemon.jvm.options=…` part of
   `org.gradle.jvmargs` has no effect under that strategy, since no Kotlin daemon starts. It is left in place:
   removing it changes the JVM arguments, and repositories with different JVM arguments stop sharing a daemon, so
   it should go from every repository in one batch (open item 3).
4. **`org.gradle.configuration-cache.problems=fail`** in all five. Every entry point that runs with the cache stores
   with zero problems: `build`, `writePublicationState`, `publishToMavenLocal` (run for real into a scratch Maven
   repository), `updateSummary` and `wrapper`. Exceptions, none of which fail under `fail`:
   1. `versionCatalogUpdate`: the plugin declares its task incompatible, so Gradle skips the cache for that build.
   2. `jibDockerBuild`: declared incompatible in `JibDockerBuildConvention` (Jib's task holds `Project` state);
      `verify-service-images.sh` runs without the cache.
   3. License audit and SBOM: our own `scripts/cyclonedx-init.gradle` uses closures over `Project`, so those scripts
      run without the cache. They run only in the maintenance pass; rewriting them as cacheable tasks is not worth
      it today.
5. **Image tags resolved lazily in the service repositories.** Each starter read the git hash for its image tag
   while configuring. Every build ran `git`, and the cache recorded its output, plus the contents of every
   directory searched on PATH, as inputs. Every commit, and every shell with a different PATH (each agent session
   has its own), invalidated the cache. The tags are now providers, resolved only when an image is built; the
   images are still tagged with HEAD.
6. **`publish-if-changed.sh` always publishes with the cache.** Its `--no-configuration-cache` default said most
   publication tasks were incompatible; a real publish into a scratch Maven repository stored with zero problems in
   swissknife, pillar, acme-schema-catalogue and lattice, and gradle-plugins already opted in. The opt-in flag went
   with it.
7. **`verify-service-images.sh` gives Jib the absolute path of `docker`.** Jib runs `docker` inside the daemon, and
   the JDK resolves a bare program name against the PATH the daemon started with. A daemon started by an app
   launched outside a shell (`PATH=/usr/bin:/bin:/usr/sbin:/sbin`) and then reused from a terminal failed with
   `Cannot run program "docker"`. Gradle's own exec API searches the build's PATH, so `git` was unaffected.
8. **Isolated Projects rejected.** In swissknife it stops at the first violation: `TestTaskConventions` reads the
   root project's name and build directory from each project. The full list of cross-project access is
   `TestTaskConventions`, `PublicationStateRegistration` (scans every subproject for `maven-publish`, so it needs
   an aggregation redesign), `SecurityScanConvention` and `ContainerBasedServiceTestConvention`
   (`project(":starter")`), and the service repositories' starter scripts (`rootProject.extra[…]`). The gain is
   capped by configuration time on a configuration-cache miss in a warm daemon, 1.3s in swissknife, the largest
   graph; a cache hit configures nothing. A cap of about a second per miss does not pay for redesigning
   publication-state aggregation on an incubating feature. Revisit if the project count grows several times, or
   when Isolated Projects leaves incubation.
9. **Measured and verified with `./gradlew build`, not `just build`,** in the consumers. `just build` first runs
   the catalog script, which would have moved pillar, modulith-example, element-service-example and examples from
   swissknife 1.0.92 to 1.0.96, an adoption change outside this plan. The service repositories were also verified
   with `verify-service-images.sh`.

### Open items

1. gradle-plugins, acme-schema-catalogue, lattice and tools still have `org.gradle.daemon=false`. The same change
   applies; their publish paths already passed with the cache. Left out because this plan named the other five,
   and gradle-plugins 1.0.61 is not yet built.
2. Resolve `docker` from the build's PATH in `JibDockerBuildConvention` (gradle-plugins 1.0.62), so a hand-run or
   IDE-run `jibDockerBuild` also works in a reused daemon. Then drop the flag from `verify-service-images.sh`.
3. Remove `-Dkotlin.daemon.jvm.options=…` from `org.gradle.jvmargs` in every repository in one batch.
4. examples' `just publish-libraries` fails on main: no module there publishes, so `publishToMavenLocal` does not
   exist. Delete the recipe or give it a module.

## Plan as written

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
