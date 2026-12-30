# Gradle configuration speed plan

## Where things stand, 28 December 2026, 04:57 GMT

Status: steps 1 and 2 done in all nine repositories; step 3 evaluated and rejected. backend-skeleton does not exist.
The follow-ups (open items 1 to 3, decisions 10 to 13, corrected decisions 3 and 7) and one review round are
reviewed (one review round, confirmed by the reviewer) and fast-forwarded onto local main in every repository; not
pushed yet.
gradle-plugins is not yet published; the version that carries the Jib convention change (commit `38c44ef`) is the
one `PublicationHashGate` picks when it publishes. Nothing is running.

Verified on the branch heads, against a scratch Maven repository: every repository's `./gradlew build` with zero
configuration-cache problems; `writePublicationState` and `publishToMavenLocal` in gradle-plugins,
acme-schema-catalogue, swissknife, pillar and lattice; `verify-service-images.sh` in modulith-example and
element-service-example; a scratch modulith-example on a scratch publish of gradle-plugins with `38c44ef` (decisions 7
and 11). The review round's builds (gradle-plugins and lattice) ran with `--no-daemon` (decision 12).

| Step | Status |
|---|---|
| 1. Daemon on locally | Done in the nine repositories; the owner's builds never pass `--no-daemon` (none runs once); agents' builds always do (decision 12) |
| 2. Configuration-cache problems fail | Done: zero problems in the nine, `problems=fail` set; exceptions below |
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
   interactive workflow, so none runs once and the owner's builds never pass `--no-daemon`. Agents' builds are the
   exception: they always run without a daemon, for isolation rather than speed (decision 12).
2. **File-system watching off (`org.gradle.vfs.watch=false`).** With the daemon on, a warm daemon reported
   `compileKotlin UP-TO-DATE` for a module whose source had just been edited: one of two edit-then-build runs was
   stale, and a 3-second pause before the build made it recompile, so the edit raced the file-system events.
   Agents and `just build` (which rewrites the catalog, then builds) edit and build within milliseconds. Watching
   off showed no measurable cost (swissknife, 5 interleaved rounds: median 2.74s off, 2.76s on). With the daemon
   off, watching never applied, so this keeps the old soundness; it also matches the rule that a gate reads its
   inputs fresh. gradle-plugins' build-logic tests pass `--no-watch-fs` to their TestKit builds for the same reason:
   three `ArchitectureTests` failed in one run with “Reusing configuration cache” right after editing the build
   script they then ran.
3. **Kotlin compiles in-process everywhere, gradle-plugins' buildSrc included; no Kotlin daemon options.**
   `kotlin.compiler.execution.strategy=in-process` suits a warm daemon: the compiler stays JIT-warm inside one JVM
   instead of a second one. buildSrc is a build of its own and did not inherit the setting: gradle-plugins' buildSrc
   `compileKotlin` started a Kotlin daemon sized by `-Dkotlin.daemon.jvm.options` (`-Xmx3g`, idle shutdown after 2
   hours). buildSrc now sets the strategy in its own `gradle.properties`, no build starts a Kotlin daemon, and
   `-Dkotlin.daemon.jvm.options` went from every repository. An earlier version of this decision said removing it
   would stop repositories sharing a daemon; it doesn't. A `-D` in `org.gradle.jvmargs` is applied per build, not
   when choosing a daemon: a gradle-plugins build without it ran in a daemon started with it.
4. **`org.gradle.configuration-cache.problems=fail`** in all nine. Every entry point
   that runs with the cache stores with zero problems: `build`, `writePublicationState`, `publishToMavenLocal` (run
   for real into a scratch Maven repository), `updateSummary` and `wrapper` in the first five; `build`, and the
   publication tasks where the repository publishes, in gradle-plugins, acme-schema-catalogue, lattice and tools.
   Exceptions, none of which fail under `fail`:
   1. `versionCatalogUpdate`: the plugin declares its task incompatible, so Gradle skips the cache for that build.
   2. Every Jib task (`jib`, `jibBuildTar`, `jibDockerBuild` and the Skaffold helpers): Jib's tasks hold `Project`,
      so `JibDockerBuildConvention` declares each one incompatible (decision 11). `verify-service-images.sh` runs
      without the cache.
   The licence audit and SBOM once ran without the cache too, through a hand-written init script holding closures
   over `Project`. `scripts/cyclonedx-init.gradle` now applies the CycloneDX Gradle plugin, which supports the cache.
5. **Image tags resolved lazily in the service repositories.** Each starter read the git hash for its image tag
   while configuring. Every build ran `git`, and the cache recorded its output, plus the contents of every
   directory searched on PATH, as inputs. Every commit, and every shell with a different PATH (each agent session
   has its own), invalidated the cache. The tags are now providers, resolved only when an image is built; the
   images are still tagged with HEAD.
6. **`publish-if-changed.sh` always publishes with the cache.** Its `--no-configuration-cache` default said most
   publication tasks were incompatible; a real publish into a scratch Maven repository stored with zero problems in
   swissknife, pillar, acme-schema-catalogue and lattice, and gradle-plugins already opted in. The opt-in flag went
   with it.
7. **The Jib convention gives `jibDockerBuild` the absolute path of `docker`** (gradle-plugins `38c44ef`). A daemon
   started outside a shell (`PATH=/usr/bin:/bin:/usr/sbin:/sbin`) and reused from a terminal failed with `Cannot run
   program "docker"`. The JDK searches the PATH the JVM started with whenever the caller passes its own
   environment, as Jib does. Gradle's exec API does too: a probe daemon started with that PATH, given a build from
   a shell whose PATH added a directory holding a test program, saw the shell's PATH in `System.getenv`, yet
   `ExecOperations.exec` and `providers.exec` failed with “Could not start”, while a `ProcessBuilder` that left the
   environment alone found the program. `git` works only because `/usr/bin/git` is on every PATH. (An earlier
   version of this decision said Gradle's exec API searches the build's PATH; `git` working never showed that.)
   The convention reads the build's PATH through a provider when `jibDockerBuild` is configured, which happens only
   in builds that run or list it, and checks its directories for `docker`, without running anything, unless
   `jib.dockerClient.executable` is set. Listing tasks with the cache on records PATH as an input of that entry.
   In such a reused daemon, `jibDockerBuild` failed on 1.0.60 and built the image with `38c44ef`.
   `verify-service-images.sh` keeps passing the path itself until both service repositories use a gradle-plugins
   version containing `38c44ef`: the
   long-lived daemon this machine's builds were using (8 hours up, over 140 builds) started with a PATH without
   `docker`, and the script without its flag failed in it on 1.0.60.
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
10. **Idle daemons exit after 30 minutes (`org.gradle.daemon.idletimeout=1800000`)**, in every repository, instead
    of Gradle's 3 hours. A daemon may grow to a 4 GB heap plus 1 GB of metaspace, with the Kotlin compiler inside
    it; one showed 2.9 GB resident. A busy daemon serves one build, so every concurrent build (agents in parallel,
    the owner's `just build-workspace` beside them) starts another, which then stayed for up to 3 hours. On 28
    December the 36 GB machine had 10.9 of its 12 GB of swap in use, and idle daemons showed 14 to 33 MB resident:
    their memory had been paged out, not freed. Builds in a working session come seconds to minutes apart, well
    inside 30 minutes; a longer gap costs one daemon start, about 20 seconds on the next build (swissknife, 24.6s
    against 4.99s warm). Shorter would make agents waiting on a review pay that start often; longer keeps idle
    gigabytes, and daemons from finished agent sessions (open item 5), around for longer.
11. **Jib's tasks are matched by the Jib plugin's package, not by name or type.** Jib's tasks share no type: `jib`,
    `jibBuildTar` and `jibDockerBuild` implement `JibTask`, the Skaffold helpers don't, and all of them hold
    `Project`. Matching the package covers every task type Jib registers, including ones a later version adds. The
    convention's test takes its task list from the same package, so it covers them too.
12. **Agents run Gradle without a daemon** (`./gradlew --no-daemon …`, or `env GRADLE_OPTS=-Dorg.gradle.daemon=false
    just <recipe>` for a recipe); decided by the lead after review. Gradle chooses a daemon by its start-up JVM
    options alone, and all nine repositories share them, so agents' sandboxed builds and the owner's builds drew on
    one pool (open item 5). Without a daemon, an agent's build runs in a process that exits with it: no sandboxed
    daemon is left for the owner's builds, and no agent build runs in the owner's unsandboxed daemon. It isolates in
    both directions, costs agents the warm daemon's speed (their builds take the old column of the timings above),
    and costs the owner nothing. Enforced from the agents' environment: the lead set
    `GRADLE_OPTS=-Dorg.gradle.daemon=false` in the Claude Code user settings (`env`), which covers every agent
    session started after it, and the `!` commands run inside one.
13. **lattice's `-Djava.net.preferIPv4Stack=true` removed, and `problems=fail` written out.** As a `-D` in
    `org.gradle.jvmargs` it took effect only in a daemon lattice started, and there it made every other
    repository's later builds IPv4-only. It had no stated reason since lattice's first commit, `72e2df5`, and no
    lattice code opens sockets; lattice's build and publication tasks pass without it. The explicit `problems=fail`
    matches the other repositories instead of relying on Gradle's default.
14. **Stay on Gradle 9 (9.9.4) until Jib stops calling `Task.getProject()` at execution time.** Gradle 9.9.4 reports
    each such call as deprecated, with "This will fail with an error in Gradle 10" (its problems report, linking the
    upgrade guide's `task_project` section, which still names Gradle 8.0 from when the deadline was first set), and
    both service repositories build their images with Jib. Evidence, checked 30 December 2026:
    1. **Jib 3.5.6**, the latest release (11 December 2026), still calls it: the task actions `buildDocker`,
       `buildImage` and `buildTar` call `getProject()` (read from the 3.5.6 jar). element-service-example's problems
       report of 28 December records it for `:migrator-postgres-starter:jibDockerBuild`. Upstream tracks it in
       GoogleContainerTools/jib issue 4468 (the Gradle 9 warning, open since December 2025, priority p3, no
       maintainer reply) and issue 3132 (configuration-cache support, open since March 2021). Pull request 4535 fixes
       both and is open, waiting for a maintainer's review (last updated 12 December 2026). Jib's tasks are already
       declared incompatible with the configuration cache (decision 11); that keeps the cache sound, but Gradle 10
       will refuse the call whatever the cache does.
    2. **version-catalog-update no longer blocks.** 1.1.2 called `Task.getProject()` from `VersionCatalogUpdateTask`
       and used `Configuration.setVisible`, which goes in Gradle 11; gradle-plugins' problems report of 28 December
       (written before the upgrade) records `:versionCatalogUpdate`. 1.1.3 (23 December 2026) fixes it
       (littlerobots/version-catalog-update-plugin issue 192, pull request 201): its task classes call `getProject()`
       nowhere and `setVisible` is gone, read from the 1.1.3 jar, where `getProject()` appears only in the plugin's
       `apply`, at configuration time. gradle-plugins 1.0.66, which every repository uses, ships 1.1.3. No build has
       written a problems report with 1.1.3 yet, so the next one should confirm it.

    Revisit when a Jib release contains the fix (pull request 4535 or another), or when Gradle 10's release nears
    without one. In that case, the fallback is a task of our own on `jib-core`, holding only configuration-cache-safe
    inputs, as the library adoption review's alternatives suggest (about 150 lines in the Jib convention).

### Open items

1. Done: gradle-plugins, acme-schema-catalogue, lattice and tools run the daemon, with watching off and
   `problems=fail`, and store with zero problems (decision 4). No exception to document.
2. Done in gradle-plugins `38c44ef`, in the next published version rather than a dedicated one (decision 7). Left:
   drop the `-Djib.dockerClient.executable` flag from `verify-service-images.sh` once modulith-example and
   element-service-example use a gradle-plugins version containing `38c44ef`, which their next `just build` after
   gradle-plugins publishes adopts.
3. Done, and buildSrc compiles in-process too (decision 3).
4. examples' and tools' `just publish-libraries` fail on main: no module there publishes, so `publishToMavenLocal`
   does not exist. Delete the recipes or give them a module.
5. Decided: agents build without a daemon (decision 12). A daemon serves every later compatible build, whoever
   starts it, so daemons crossed agents' sandboxes both ways. An agent's build ran in a long-lived daemon started
   outside any sandbox (8 hours up, over 140 builds) and opened a direct network connection, which the agent's own
   sandbox refuses. A daemon started inside the sandbox reaches the network only through the sandbox's proxy, which
   Java ignores (Jib's registry pull failed with `SocketException: Operation not permitted`), so an owner's build
   that reuses it cannot download dependencies or pull images. The rule is enforced from the agents' environment
   (decision 12); left: sessions started before that setting, and a daemon a sandboxed process already started still serves later builds until it idles out (decision 10)
   or is stopped (the workspace `CONTEXT.md`, “Sandbox / Network Restrictions”, says how).
6. Already there before this plan's changes: Jib starts the registry credential helpers (`docker-credential-*`) by
   bare name through `ProcessBuilder` with its own environment, so in a daemon whose start-up PATH lacks them they
   are not found, and Jib falls back to anonymous registry pulls. Backlog, not fixed.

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
