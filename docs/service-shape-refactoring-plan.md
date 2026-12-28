# Service shape refactoring plan

Date: 27 December 2026. Status: in progress. This document is the complete brief for an agent carrying out the changes. It records what was decided, what was rejected, the current state of every affected repository, the target code, the order of work, and how to verify each step.

## Where things stand

28 December 2026, afternoon. Swissknife 1.0.93 published (`53ac63b`, state `b3cdeda`; random-port servers bind without address reuse; both reviewers confirmed). Phase 5 docs sweep committed (workspace `187cef6`, swissknife `e8f01be`, pillar `73c2137`, element `21a0d39`, modulith `ba1b00c`, D16 and D22 rewritten in `9fecd46`), one docs review running. Running: swissknife 1.0.94 (specified-port reuse test, `listeningChannel` before start, shadowing test comment, `LocalWebService` removed as unused). Waiting on the owner: `just build-workspace` (gradle-plugins 1.0.61, every repo onto swissknife 1.0.93), pushes, and the refuse-before-building design call. Earlier today: configuration sweep done and reviewed; ready to push: swissknife `add5527`, pillar `1a79c84`, examples `6ef1c25`, modulith-example `d3b9964` (plus plan commits). Element-service-example `6ff1d5b` is also ready: an in-process run that failed 15 of 17 tests with empty main-port 500s was a local desktop app (Personal Print Manager) holding a loopback port that macOS handed to Jetty's wildcard bind because address reuse is on by default. Swissknife 1.0.93 (`4520182`, unpublished, under two reviewers) adds `jettyLoomServer(port)`, with address reuse only for specified ports, used by `HttpApi` and `LocalWebService`; the readiness follow-ups move to 1.0.94. Services ready to push after the split: modulith `4539260`, element `c20a78a` (reviewed; `Service.kt` identical to `5cccd41`/`6ff1d5b`; shared test environment helper, timeout test through `withStartedService`; low: a stop failure in that helper replaces the start failure). Earlier: the next change (modulith `6f94981`, element `0f81853`) failed review on its stop-on-refusal part (untested, misses refusals from client settings, a second stop list, a catch of every exception); split per working-together rule 14: `Service.kt` restored, the cleared test fixes landing, and “a service refuses before building anything” (read and check every setting, client and module, before building, naming every problem at once) designed as its own change: design written (settings read in one phase that refuses once, module factories returning a definition whose `create(clients)` cannot refuse, swissknife collector and clients from read settings); recommended to the owner as the agreed direction, deferred until a second problem in one deployment costs a restart; owner's call pending. Swissknife 1.0.93 fix round running: `jettyLoomServer` internal, `LocalWebService` on `HttpApi`, test reads `SO_REUSEADDR` from the bound socket. Backlog: bind local and in-process servers to loopback only (`127.0.0.1` and `::1`); `ExampleTests` uses `JettyLoom(0)`; Docker Desktop host ports unchecked. Swissknife backlog: `OutOfRange` carries the accepted range instead of pre-worded text, so tests assert one domain value. Pushing is blocked from the agent session (SSH to GitHub); the owner pushes. Waiting on the owner's `just build-workspace` for gradle-plugins 1.0.61 (`bc2a661`, unbuilt, push after it passes). Next change on the services (review, low, introduced): refusal tests leak the Pulsar client and meter registry built before the refusal (close what was built, or read module settings before creating clients); modulith's second instance in the timeout test starts outside its `try`; `ACCEPTED_DURATIONS` restates swissknife's range wording; the base test environment is built twice in modulith's in-process tests; the timeout test's second instance shares the group name, which splits messages once a consumer is wired. Then the phase 5 sweep, then the Gradle configuration speed plan.

History of this batch: pillar 1.0.65 published (`11ebb99`, state `1a79c84`) after two reviewers confirmed the fix round (D27). Examples `6ef1c25` (30 tests), modulith-example `5cccd41` (63 + 13 containerized) and element-service-example `3740fa5` (485 + 19) are on swissknife 1.0.92 / pillar 1.0.65, green, committed locally: configured startup and health readiness, retry settings, modulith's `modules.payment_command_endpoint.processing.timeout` (10s), element's typed repository types, module roots refusing unknown keys, element's chart deriving `HEALTH_READINESS_TIMEOUT` from the probe timeout. Review: examples ready; both services need a fix round (no tests of the new settings and refusals, the chart rendering a refused `0s` when the probe timeout is 1s, doc comments on private declarations), plus module roots derived from module names, a named default and README fixes. Running: that fix round. Proposed follow-ups: refuse unknown keys under `modules` itself (a misspelt module name is silently ignored); one service-level collector so every configuration problem is named on the first start; a typed outcome for a payment past its timeout (today a 500 after the command is already published, so a retrying client can pay twice); `enableServiceLinks: false` in element's chart; the health server starting only after up to 30s of startup readiness, against a 60s startup probe the chart doesn't tie to `STARTUP_READINESS_TIMEOUT`; examples' `PulsarMessagingTests` sets process-wide logging in `init` (already there).

1. Phase 0 done: all five repos built green unmodified.
2. Phases 1 to 4 done on swissknife 1.0.86 and pillar 1.0.63, all green, committed locally, not pushed (SSH to GitHub is blocked from the agent session). Swissknife `ce476da`, pillar `89b82f9`, modulith-example `5dad808`, element-service-example `8b6201c`, examples `328137a`.
3. Swissknife 1.0.87 published (`f717a3b`): revised D10, client shutdowns on the `ClientAndCheck` pairs (fixing the hidden `PulsarClient.shutdown()` extension), `MeterRegistry.shutdown()` in a new micrometer-utils, `PulsarClientConfiguration` in a new pulsar-domain, client factories taking configuration objects, `ServiceInfo` as an interface (D23), and the log-capture fixture in logger-test-utils.
4. Swissknife 1.0.88 (`078f159`, managed shutdown, D25), 1.0.89 (`8471c7e`: `WebService` companion, D5 reversed, `ServiceInfo.description`, capture re-hook) and 1.0.90 (`2b0f784`: `logging-standard-test-configuration` carried by `test-utils`, shaded Pulsar log defaults, no swissknife test writes process-wide state) published. Pillar 1.0.64 published (`4f14d33`): companions restored, bookends with identity, test pod stops every container then reports.
5. Services done on swissknife 1.0.91 / pillar 1.0.64, green with `just build`, committed locally: modulith-example `2e1aa1b`, element-service-example `7c523d0`. Swissknife 1.0.91 (`7e06afa`) reshaped the client factories (D18), made Pulsar's lookup timeout visible (D16) and bounded readiness checks (D22). The owner's `[agent]` TODOs in modulith's `Service.kt` are resolved; literal-through-`let` constructions are direct in both services (110 sites). Both `Service.kt` files differ only in name, the Postgres client, their modules and modulith's account-processor TODO. Under the owner's review.
6. Swissknife 1.0.92 published (`add5527`, tested head `0a88851`), reviewed by two independent reviewers over three rounds: the workspace-wide configuration sweep below. Typed settings with units and declared defaults (Pulsar `connection`/`operation`/`lookup.timeout` `30s`; `postgres.connection.timeout` `5s`, TCP connect only, below `postgres.pool.acquire.timeout` `10s`, which bounds getting a connection; `postgres.pool.maximum.size` passed only when set; `startup.readiness.timeout` `30s`; `health.readiness.timeout` `5s`; logging keys under their existing variable names); typed `ConfigurationProblem`s refused together as `ConfigurationRefused`; unknown keys under a configured root reported by default (`UnknownKeys.Report`) and refusable per configuration, because `pulsar` and `postgres` are not product prefixes (Kubernetes service links, Pulsar's own `-Dpulsar.*` flags), against configuration rule 11's Refuse default, pending the owner's sign-off, as is the 5-second connect default; connection-URL options and Pulsar `…Ms` names that duplicate a typed setting refused; readiness checks run concurrently on the IO dispatcher, each bounded, a throwing check failing only itself. Running: pillar 1.0.65 (event-processing retry delays as settings), then examples and both services. 1.0.94 follow-ups: one readiness check in flight per component (a blocking check that ignores cancellation holds an IO thread per probe), checks on a capped IO view, a check's exception logged under its component, `ReadinessAware` KDoc saying checks must suspend.
   Originally planned: the startup readiness check gets its own configured bound, `startup.readiness.timeout`, default 30 seconds to cover client warm-up (lazy connection, DNS, TLS, the first lookup) as well as the dependency; the health endpoint keeps its 5-second probe bound (owner, 27 December 2026). Services stay fail-fast: with Pulsar down no service comes up, the orchestrator restarts them with backoff; the start-degraded alternative (readiness false until dependencies answer, modules retrying their start) is revisited only if restart churn or slow recovery after outages bites. With it, a workspace-wide configuration sweep (owner, 27 December 2026): every setting typed, durations with units, each declared with its default and meaning by the component that reads it (configuration rules 2, 3 and 5); no raw untyped maps such as Pulsar's `…Ms` names, no hard-coded timeouts. Pulsar client timeouts become typed keys (`pulsar.connection.timeout`, `pulsar.operation.timeout`, `pulsar.lookup.timeout`, `30s`). The audit runs first, read-only; implementation follows the owner's `build-workspace`. Then the phase 5 sweep across all five repos (examples moves to the new versions; workspace `CONTEXT.md` still names `CompanyConventions`; swissknife `CONTEXT.md` still tells consumers to add the test logging module themselves); then push every repo's tested commit (blocked from this session: SSH to GitHub); then the Gradle configuration speed plan.
7. gradle-plugins 1.0.61 (`bc2a661`, built and published by the owner's next `just build-workspace`) enables Kotlin's experimental companion extensions (`-Xcompanion-blocks-and-extensions`) in every module: they need the flag where declared and where called. It makes `companion fun PulsarClient.create(…)` possible on Java types; nothing uses it yet. `ensureDrivenAdaptersAreReady()` keeps its name and its check-once, fail-fast behaviour (owner, 27 December 2026).
8. Backlog: swissknife's 29 literal-through-`let` constructions, plus a build check refusing the pattern (code-style rule 22); the readiness timeout could come from configuration once a deployment needs it under its probe timeout; `DatabaseClient.withReadinessCheck()` is Postgres-specific on a generic type and wants a Postgres-specific name once a second database arrives; openapi-parser sets a system property in production code; more shaded Pulsar packages could get level defaults; the `securityScan` Gradle convention could set `LOGGING_LEVEL_DEFAULT=WARN` in one place; pillar's correlation-logging test utils could take `haveContextForkedFrom` for log entries, removing a local copy in each service; modulith-example carries unused Postgres modules and dependencies; element's packages and README say "example" where its service is `element-example-service`; element's hand-run `LocalExampleServiceStarter` stays in its in-process test sources for now (owner, 27 December 2026), configuring logging itself because JUnit's listener never runs for a `main`, with fixed ports and nothing stopped on exit; effective settings (retry delays and the rest) are never logged at start (configuration rule 6); pillar's older `MessagingEventProcessorTests` titles state outcomes (“the delay between retries doubles up to a minute”) against test-style rule 2; next pillar change: `eventProcessingRetryMaximumDelay`'s KDoc says it reads only the raw setting (the processor derives the effective maximum) and `defaultInitialDelay` gets a KDoc (both reviewers of 1.0.65, low); a swissknife `Key.whenSet()` helper would remove the paired optional/required keys (`poolMaximumSize`, `maximumDelayWhenSet`).
9. Agreed, not scheduled: logging goes through swissknife's process-wide `JvmLoggerFactory`, against architecture rule 19 (logging travels as context, no process-wide state). Revised D10 builds on that factory as all existing logging does. Fix it eventually as its own piece of work, outside this refactoring.
10. Decided since: D23 to D26 below, and D5 reversed; code-style rule 25 states its two exceptions (receivers that restrict where an extension is available, inputs an entry point takes because its role could use them); README principle 5 now covers every public entry point.

## Why

The `Service` class in modulith-example (and its near-twin in element-service-example) reads worse than the architecture it expresses. The specific irritants, in the order they were raised:

1. `stopReportingFailure` / `closeReportingFailure` wrappers around every shutdown step, with a try/finally, mixing `stop` and `close` vocabulary, logging "stopping" explicitly in `Service` and "stopped" implicitly inside the wrapper.
2. `CoreDataGenerator` is a bad name for a composite of random, time, and unique-id generation, and `CoreDataGenerator.provider(environment)` reads oddly.
3. `CompanyConventions` is a vague name for the aggregate of all convention interfaces.
4. `OpenApiProvider.standard` does not say standard what. The standard is a location, `api/api.yaml`. The file already carries a TODO to move it to pillar.
5. `with(ServiceModule) { setOf(...) }` to wire modules, because module factories are extension functions on `ServiceModule.Companion`.
6. Two private `httpEndpoints` getters in `Service` that every web service would copy.
7. `ensureAllDrivenAdaptersAreAvailable` uses "available" where the domain word is readiness.
8. Templated/shared code logs under its own class name (for example `IndependentShutdown`), losing the identity of the component it acts on.

## Decisions

| # | Decision |
|---|---|
| D1 | Rename `CoreDataGenerator` to `Generators`. Factory becomes `Generators.from(environment)`. Constructor parameters named `coreDataGenerators` become `generators`. |
| D2 | Rename `CompanyConventions` to `Conventions`. Implementations keep their names: `AcmeConventions`, `ExampleConventions`. |
| D3 | Rename `OpenApiProvider.standard` to `OpenApiProvider.WithStandardLocation` and move it from swissknife to pillar, resolving the existing TODO. The standard location is a company convention. |
| D4 | Introduce `ModuleHost` in swissknife service domain. It holds `val modules: Set<ServiceModule>`. Module factories become extension functions on `ModuleHost` instead of on `ServiceModule.Companion`. Services declare `override val modules = setOf(...)` with plain factory calls. No `with(...)`, no builder. |
| D5 | Reversed 27 December 2026 (swissknife 1.0.89). `WebService` no longer implies `ModuleHost`: `interface WebService : WithWebInterface, Startable, Stoppable` with a companion for service factories. Each service's private class declares `ModuleHost` itself, so callers, who only ever see a `WebService` (D26), never see its modules. The original reason (saving each service from declaring it) went away once the class became private. |
| D6 | Lifecycle vocabulary is `start` and `stop` everywhere. No `close` in service code. Foreign closeable types get `shutdown()` extensions in the library that wraps them. |
| D7 | Replace `stopReportingFailure` / `closeReportingFailure` with `shutdown()` extensions: on `Stoppable`, on `Iterable<ServiceModule>`, on `PulsarClient`, on `MeterRegistry`, on `DatabaseClient` (element service). `shutdown()` logs stopping, stopped, and failed to stop, symmetrically, and never throws except `CancellationException`. Startup still fails fast with plain `start()`. |
| D8 | `modules.start()` and `modules.shutdown()` collection extensions in swissknife service domain. Start in name order, shutdown in reverse name order. |
| D9 | Add a `nonCancellable { }` block helper in swissknife. `Service.stop()` is `nonCancellable { ... }` with a flat sequence. No try/finally. |
| D10 | Revised 27 December 2026. Templated code logs under the logger of the component it acts on, computed from the component, never carried by it. A component's logger is a function of its class: `JvmLoggerFactory.forLoggable(instance)` gives the same name, and with a per-class cache the same logger object, as the class's own `companion object : Loggable()`. A new swissknife module `logger-extensions` holds `val Any.logger: Logger`, consumed with `implementation` scope only by the modules whose shared lifecycle code needs it, so it never reaches consumers' compile classpath. Shared code reads `logger.logShutdown { stop() }` and `module.logger.info { "Started" }`. `Startable` and `Stoppable` stay plain contracts; lifecycle types gain no logger members. Foreign clients log under their interface name, because their runtime classes are shaded or anonymous. Files importing `Any.logger` hold no classes with their own `Loggable` companions. Log capture in tests goes through a parallel-safe fixture, never by overwriting the global logging function. The first version (lifecycle interfaces extending `LoggableType`) shipped in swissknife 1.0.86 and is reverted in 1.0.87; see rejected directions. |
| D11 | Move the `httpEndpoints` getters to swissknife service/http domain as common extensions (see target code). Delete both private getters from each `Service`. |
| D12 | Rename `ensureAllDrivenAdaptersAreAvailable` to `ensureDrivenAdaptersAreReady` in both services. Do not rename to `await...`: the readiness check is a single attempt, nothing waits or polls, so `await` would overpromise. |
| D13 | The service name stays explicit in the companion object. It is operational identity: `ServiceInfo.withModuleName` builds messaging group names from it (`modulith-example-service.deposit-event-endpoint`). Never derive it from the class or package. Logger names are cosmetic and safe to derive; service names are not. |
| D14 | Adapter property names stay: `mainHttpDrivingAdapter`, `healthHttpDrivingAdapter`. Do not rename to main/health interface; `WebInterface` already means the pair of ports. |
| D15 | `start()` stays cancellable. Only `stop()` is `nonCancellable`. Shutdown releases resources and must complete; startup aborting is legitimate and a hanging startup must remain interruptible. |
| D16 | Done in swissknife 1.0.92: the Pulsar client's timeouts are typed settings declared by `PulsarClientConfiguration`, `<root>.connection.timeout`, `<root>.operation.timeout` and `<root>.lookup.timeout` (`30s` each, from `1ms` to `Int.MAX_VALUE` milliseconds), applied through `ClientBuilder`'s typed setters, so the effective policy is visible and any source can override it. The lookup timeout is its own setting, since the readiness check is a lookup. Any other Pulsar setting goes under `<root>.configuration.<name>` by the name `loadConf` accepts; an unknown name is refused, and so is a setting given both there and by its typed key. The same rule covers the SQL client (`<root>.connection.timeout` `5s`, `<root>.pool.acquire.timeout` `10s`, `<root>.pool.maximum.size` derived by the pool unless set) and the process halter (`shutdown.grace.period`, `30s`, through `ProcessHalter.fromEnvironment`). No hard-coded timeouts in service code. History: 1.0.87 and 1.0.91 declared Pulsar's defaults in `PulsarClientConfiguration.defaultSettings` under the environment's `…Ms` values; 1.0.92 replaced them with the typed settings. |
| D17 | Both HTTP driving adapters are created with `create`. Today `EndpointHttpDrivingAdapter.create(...)` (pillar, internal constructor, context receivers for generator and API definition) sits next to direct `HealthHttpDrivingAdapter(...)` construction (swissknife, public constructor, no contexts). Add a companion `create(environment, meterRegistry, checks)` to `HealthHttpDrivingAdapter`, make its constructors internal, and update both services. Uniform with the `Application.create` pattern. |
| D18 | Shape revised 27 December 2026 (swissknife 1.0.91): a client reads from the client, `ServiceProperties.pulsar.newClient(environment).withReadinessCheck()` (element: `ServiceProperties.postgres.newClient(environment).withReadinessCheck()`). `PulsarClientConfiguration.newClient(environment, customize)` (pulsar-utils) and `SqlConnectionConfiguration.newClient(environment, customize)` (sql-reactive-utils) create a client; `PulsarClient.withReadinessCheck()` and `DatabaseClient.withReadinessCheck()` (sql-postgres-utils) pair it with its check. The `ClientAndCheck.pulsarClient(…)` / `postgresClient(…)` factories are gone. Original decision: client factories move to swissknife, customizable per service. `PulsarClient.create(environment, configurationRoot, customize)` in pulsar utils returning `ClientAndCheck<PulsarClient>`; same shape for the SQL client in sql reactive utils. Configuration from the environment by default, a builder customizer lambda for the one place that needs to differ, so one service can change timeouts, threads, or TLS without changing the other. Deletes the duplicated private `pulsarClient(environment)` (both services) and `sqlClient(environment)` (element). D16 timeout defaults live in the factory configuration. Placement check, 27 December 2026: pulsar utils does not currently depend on configuration domain and sees no `Environment`. Add the `configurationDomain` dependency to pulsar utils; precedent exists in web api utils, service domain, and core utils, and there is no cycle. Do the equivalent check for sql reactive utils before placing the SQL factory. |
| D19 | Shutdown grace period is one configured value. The Helm chart passes it through configuration, `ProcessHalter` reads it from the environment. The chart is not currently used; fix it anyway so it cannot drift. Align with the chart's termination grace period. |
| D20 | No rollback on start failure. In production a failed `start()` exits the process and the shutdown hook stops whatever started; killing is the rollback. `stop()` must be safe on a partially started service. Add rollback only if test pollution from half-started modules is observed. |
| D21 | The commented-out OpenTelemetry line in both `Service` classes stays. It is a deliberate reminder, not dead code to clean up. |
| D22 | Health checks and start-up readiness derive from one declared driven-adapters set: `private val drivenAdapters = setOf(pulsarClient)` (element: `setOf(sqlClient, pulsarClient)`). The health adapter takes `HealthHttpDrivingAdapter.create(…, checks = drivenAdapters)` and runs the checks at once, each bounded by `health.readiness.timeout` (`5s`; element's chart sets it a second below the readiness probe's timeout). Start-up calls `drivenAdapters.checkStartupReadiness(environment)`, bounded by `startup.readiness.timeout` (`30s`), and writes `ifFailed { error(it.reason) }`. Both timeouts accept `1ms` to `Int.MAX_VALUE` milliseconds. Each check runs on `Dispatchers.IO`, and a check that throws or blocks fails on its own, so a closed or hanging client, or a pool with no free connection, reports not ready instead of hanging. Set, not list: order does not matter for checks. Shutdown sequencing of clients stays explicit in `Service.stop()`. History: 1.0.91 had `http4kReadinessChecks` and one shared `defaultReadinessTimeout` (5 seconds); 1.0.92 replaced them with the two typed settings. |
| D23 | A service instance's identity is an ambient context parameter (code-style rule 21, the caller's identity, in scope once). `ServiceInfo` becomes an interface in swissknife with a private data implementation; services declare `ServiceInfo by ServiceInfo.fromEnvironment(environment, serviceName)` in the class header beside `Generators` and `Conventions`. Module factories and pillar's `logServiceStarted()` / `logServiceStopped()` take `context(service: ServiceInfo)`; the explicit `instanceInfo` argument goes. The bookends then carry the service name and instance id (architecture rule 21), replacing the old "instance with ID … is shutting down" line. Decided 27 December 2026. |
| D24 | Module factories keep taking `environment` even where today's module reads no configuration. An entry point's inputs follow what its role could use, never what today's implementation reads (programming principles README, principle 5, generalised on 27 December 2026; code-style rule 25 links to it). Decided 27 December 2026. |
| D25 | Managed shutdown, superseding the per-component shape of D7 and the explicit `nonCancellable` of D9. Swissknife core-domain gets `LifecycleManager` (it manages its components' lifecycles) with `stopAll(steps: suspend ShutdownScope.() -> Unit)`: non-cancellable, every step runs, each logged as stopping, stopped or failed under its component's name, and if any failed it throws once at the end with every failure attached, so a resource left open is never silent. `ShutdownScope.stopping(component, namedAfter = component::class) { … }` is the single policy point; `shutdown()` stays the public verb, as extensions with `context(shutdown: ShutdownScope)` on `Stoppable`, `Iterable<ServiceModule>`, the client pairs, `DatabaseClient` and `MeterRegistry`, so they compile only inside `stopAll { }`. No `Logger` in the API: the manager names lines from the component's class, or from `namedAfter` for third-party types whose runtime class is shaded or anonymous. Services declare `LifecycleManager by LifecycleManager.standard` and write `override suspend fun stop() { stopAll { … }; logServiceStopped() }`: the `--Service stopped--` bookend comes after `stopAll`, mirroring `start()`, so it is logged only when every component stopped, and a failed shutdown never reads as clean. Future policy (a time bound per step within the configured grace period, for the hanging-stop risk) goes in the manager. Decided 27 December 2026. |
| D26 | `Service` is a `private class`, created only through a factory on `WebService`'s companion that returns `WebService`: `fun WebService.Companion.modulithExample(environment: Environment, generators: Generators = Generators.from(environment)): WebService` (element: `elementExample`). Delegation in the header keeps putting capabilities in scope once (`Generators`, `Conventions`, `ServiceInfo`, `LifecycleManager`, `OpenApiProvider`), and none of it leaks: from outside a service is only a `WebService`. Starters and tests use the factory; the `serviceName` companion is private to the file. Same shape as module classes behind factories returning `ServiceModule`. Private, not internal: the starter modules have no tests needing the concrete class (code-style rule 26). Rejected: a public type per service, with no service-specific user (principle 7). Decided 27 December 2026. |
| D27 | Pillar's event-processing retry delays are one service-wide setting under `event.processing.retry` (`initial.delay` 1s, `maximum.delay` 1m, derived as max(1m, initial) when only the initial is set), read by every processor in the service and covering acknowledgement retries too. No per-processor scope: no processor needs its own tuning yet (principle 7), and adding nested per-processor keys later, with the service-wide value as fallback, breaks nothing. Unknown keys under the root are refused (configuration rule 11): only pillar sets keys there, unlike `pulsar`/`postgres`, so a misspelling must stop start-up rather than run on the default. Both reviewers of pillar 1.0.65 raised the refusal; decided 27 December 2026. |

## Rejected directions

Do not reintroduce these. Each was considered and rejected on 27 December 2026.

- Top-level module factory functions. They would appear in completion everywhere and be hard to discover in the right context. Context parameters fence callability, not discoverability. The receiver (`ModuleHost`) is the discoverability fence.
- A `modules { }` builder DSL. Unnecessary once factories hang off `ModuleHost` and plain `setOf` works.
- Moving failure reporting into `stop()` / `close()` implementations, or changing the `Stoppable` contract so `stop()` never throws. Reporting stays outside the types, in the `shutdown()` extensions.
- Renaming the `Stoppable.stop()` member to make room for a plain `stop()` extension. `shutdown()` as the extension name achieves the reading without touching every implementation.
- Passing component name labels to stop functions. Log identity comes from the logger name, resolved from the receiver class (D10).
- Templating the whole lifecycle: a `NamedService` interface with driven/driving adapter getters and templated start/stop, dissolving modules as lifecycle units. Too much templating for the current number of services. `Service` keeps its own explicit sequence; only the module collection and per-component shutdown are templated.
- Deriving the service name from the class via the logging name resolver (see D13).
- `awaitAllDrivenAdapters...` naming without polling semantics (see D12).
- Lifecycle interfaces extending `LoggableType` (the first D10, shipped in swissknife 1.0.86). It gave every service, module and adapter public `logger`, `logger()` and `logger(name)` members; silently rebound plain `logger` inside classes with `Loggable` companions and inside `apply {}` / `with {}` on lifecycle objects; forced three `logger` overrides on classes delegating two lifecycle interfaces; and made single delegation log under the delegate's name.
- A `LoggerFactory` context parameter on the lifecycle helpers. It spreads to every caller, cannot have a default, and supplying it by delegation makes each service a public `LoggerFactory` that can reconfigure global logging. Its one real gain, test isolation, is delivered for all logging by the capture fixture instead.
- `companion object : Loggable(NAME)` with explicit names. Shared code cannot reach a companion from an instance without reflection, and a name string drifts from the class it names.
- Logging the lifecycle lines inside each `start()` / `stop()`. Twenty-nine copies, silent gaps where one is forgotten, and the failure line and foreign clients would still need the shared path.
- A public `Any.logger` (or `Stoppable.logger`) extension on consumers' classpath. It reintroduces the API leak and the rebinding for every file that imports it; the `implementation`-scoped module keeps it inside the library.
- A plain-string `Logger.info(message)` overload. A second, eager way to do what `info { }` does.
- `tryStop()` as the public verb. `shutdown()` reads better and stays.
- A public `Logger` extension as the shutdown policy (`logShutdown`, shipped in 1.0.86 and 1.0.87). It named the side effect, not the purpose, and put the logger in the API; D25's `ShutdownScope.stopping` replaces it.
- Swallowing failures during shutdown without reporting them at the end. A resource left open in a JVM that keeps running would only leave an error line; D25 throws once at the end instead.
- A `ShutdownScope` passed as a receiver with `shutdown(component)` call sites. It reads well in the library, but the owner kept the `component.shutdown()` call sites with a context parameter.

## Current state

Repositories, all under `github.com/sollecitom`:

| Repo | Role | Version / notes |
|---|---|---|
| swissknife | General-purpose libraries. Nothing company-specific. | `currentVersion=1.0.85` in `gradle.properties`. Publishes to Maven Local. |
| pillar | Company-specific (Acme) libraries on top of swissknife. Depends on swissknife and acme-schema-catalogue. | `currentVersion=1.0.62`. Publishes to Maven Local. |
| modulith-example | Template modular monolith service. Banking scenario. | Pins swissknife 1.0.85, pillar 1.0.62 in `gradle/libs.versions.toml`. |
| element-service-example | Real-shaped sibling service. Compliance plans. Same `Service` shape plus a SQL client. | Pins swissknife 1.0.85, pillar 1.0.62. |
| examples | Example modules and exercises. | Uses `CoreDataGenerator` in 7 test files. |
| backend-skeleton | Checked: no affected symbols. | No action. |

Build and publish mechanics, from each repo's `CONTEXT.md` and `justfile`:

- `./gradlew build` builds and tests. `just build` is the shortcut. In modulith-example and pillar, `just build` first runs `../scripts/update-internal-catalog-versions.sh .` to refresh internal dependency versions in the catalog. Those scripts live in the parent workspace, not in the repos.
- Publishing is to Maven Local only: `./gradlew publishToMavenLocal` or `just publish`, only when artifacts changed. Version comes from `currentVersion` in `gradle.properties`. Bump it when publishing breaking changes.
- Consumers pin exact versions in `gradle/libs.versions.toml` (`sollecitom-swissknife`, `sollecitom-pillar`). After publishing a new library version, update the pins in pillar, modulith-example, element-service-example, and examples, or run the catalog update script where available.
- Read each repo's `CONTEXT.md` before working in it. Swissknife and pillar both have one. Modulith-example's README describes the module archetypes.

Usage counts at plan date, files containing the symbol / total hits, `.kt`, `.kts`, `.md`:

| Symbol | element | modulith | swissknife | pillar |
|---|---|---|---|---|
| `CoreDataGenerator` | 114 / 248 | 28 / 71 | 25 / 55 | 88 / 191 |
| `CompanyConventions` | 5 / 10 | 5 / 10 | 0 | 4 / 7 |
| `stopReportingFailure` | 1 / 4 | 1 / 4 | 2 / 4 | 0 |
| `closeReportingFailure` | 1 / 4 | 1 / 3 | 2 / 3 | 0 |
| `OpenApiProvider` | 5 / 10 | 4 / 8 | 7 / 12 | 0 |
| `WebService` | 1 / 2 | 1 / 2 | 4 / 4 | 0 |
| `ServiceModule` | 4 / 20 | 4 / 16 | 4 / 5 | 0 |
| `with(ServiceModule)` | 0 | 1 / 1 | 0 | 0 |

GitHub code search undercounts these private repos. Grep local clones for ground truth.

Key current files:

- swissknife `modules/core/utils/.../CoreDataGenerator.kt`: `interface CoreDataGenerator : RandomGenerator, TimeGenerator, UniqueIdGenerator` with companion. `CoreDataGeneratorProvider.kt` in the same package: internal provider class plus `fun CoreDataGenerator.Companion.provider(environment, clock, randomSeed)`.
- swissknife `modules/core/domain/.../lifecycle/IndependentShutdown.kt`: `stopReportingFailure`, `closeReportingFailure`, private `IndependentShutdown : Loggable()`. Tests: `IndependentShutdownTests.kt`. Introduced 7 October 2026.
- swissknife `modules/core/domain/.../lifecycle/Startable.kt`, `Stoppable.kt`: single suspend methods with default empty bodies.
- swissknife `modules/logger/core/.../loggable/Loggable.kt`, `LoggableType.kt`: `LoggableType` declares `val logger`, `fun logger()`, `fun logger(name)`. `Loggable` base class implements it via `loggerFactory.forLoggable(this)`. `DefaultLoggerFactory.forLoggable` resolves the name from the runtime class via `LoggingNameResolver`, which unwraps companion objects and returns the fully qualified class name.
- swissknife `modules/service/domain/.../ServiceModule.kt`: `interface ServiceModule : Startable, Stoppable { val name: Name; companion object }`. Same package: `ServiceInfo.kt`.
- swissknife `modules/service/http/domain/.../ServiceModuleWithHttpDrivingAdapter.kt`: `val httpEndpoints: Set<Endpoint>`.
- swissknife `modules/web/service/domain/.../WebService.kt`: `interface WebService : WithWebInterface, Startable, Stoppable`. `LocalWebService` in web/service/utils implements `WithWebInterface, Startable, Stoppable` directly and must keep compiling unchanged.
- swissknife `modules/openapi/provider/.../StandardOpenApiProvider.kt`: private singleton delegating to `LocationBasedOpenApiProvider("api/api.yaml")`, exposed as `OpenApiProvider.Companion.standard` and `OpenApiLocationProvider.Companion.standard`. Carries `// TODO move this to Pillar`.
- swissknife `modules/sql/reactive/utils/.../SqlConnectionOptionsExtensions.kt`: `fun DatabaseClient.close()`. Element service uses it.
- pillar `modules/acme/conventions/.../CompanyConventions.kt`: aggregate interface plus `AcmeConventions` and `ExampleConventions` objects.
- pillar `modules/prometheus/micrometer/registry/.../PrometheusMicrometerRegistryConventions.kt`: `prometheusMeterRegistry()` factory. Home for `MeterRegistry.shutdown()`.
- pillar `modules/service/logging/.../ServiceLoggingConventions.kt`: `logServiceStarted()` / `logServiceStopped()` extensions on `Loggable`, fixed messages `--Service started--` / `--Service stopped--`, context `LoggingConventions`.
- modulith-example `content/service/starter/.../Service.kt`: the class that started this. Modules wired with `with(ServiceModule) { setOf(...) }`. Factories in each module's implementation file as `ServiceModule.Companion` extensions with context parameters (`WithDefaultLocale`, `CoreDataGenerator`, `MessagePropertyNames`, and `HttpApiDefinition` for HTTP modules).
- element-service-example `content/service/starter/.../Service.kt`: near-twin, differences in the element section below. Factories called with explicit `ServiceModule.` prefix, no `with(...)`.

Account event processor note: modulith-example's account-event-processor module exists and its shell is complete, but every application handler is a TODO stub. It is deliberately not wired into `Service`. The TODO comment in `Service.kt` stays. Do not wire it as part of this refactoring. Its factory still gets the `ModuleHost` receiver change so it stays consistent.

## Target reading

Modulith-example `Service`, imports aside. This is the definition of done for the service shape:

```kotlin
class Service(private val environment: Environment, generators: Generators) :
    WebService,
    Generators by generators,
    Conventions by ExampleConventions,
    OpenApiProvider by OpenApiProvider.WithStandardLocation {

    constructor(environment: Environment) : this(environment = environment, generators = Generators.from(environment))

    private val meterRegistry = prometheusMeterRegistry()
    private val instanceInfo = ServiceInfo.fromEnvironment(environment, serviceName)
    private val pulsarClient = pulsarClient(environment)

    override val modules = setOf(
        depositEventEndpoint(pulsarClient.value, instanceInfo, environment), // TODO where's the account event processor?
        paymentCommandEndpoint(pulsarClient.value, instanceInfo, environment),
    )

    private val healthHttpDrivingAdapter = HealthHttpDrivingAdapter(environment = environment, meterRegistry = meterRegistry, checks = setOf(pulsarClient.http4kReadinessCheck))
    private val mainHttpDrivingAdapter = EndpointHttpDrivingAdapter.create(endpoints = httpEndpoints, environment = environment, meterRegistry = meterRegistry)
    override val webInterface by lazy { WebInterface.local(port = mainHttpDrivingAdapter.port, healthPort = healthHttpDrivingAdapter.port) }

    override suspend fun start() {

        ensureDrivenAdaptersAreReady()
        modules.start()
        mainHttpDrivingAdapter.start()
        healthHttpDrivingAdapter.start()
        logServiceStarted()
    }

    override suspend fun stop() = nonCancellable {

        mainHttpDrivingAdapter.shutdown()
        modules.shutdown()
        healthHttpDrivingAdapter.shutdown()
        pulsarClient.value.shutdown()
        meterRegistry.shutdown()
        logServiceStopped()
    }
    // pulsarClient(environment) factory, ensureDrivenAdaptersAreReady, companion with serviceName unchanged in shape
}
```

Note `ModuleHost` is not declared on the class: `WebService` implies it (D5). `modules` is an override. `httpEndpoints` resolves from the common extension (D11).

New library code, target signatures:

```kotlin
// swissknife service domain
interface ModuleHost {
    val modules: Set<ServiceModule>
}

suspend fun Iterable<ServiceModule>.start()
suspend fun Iterable<ServiceModule>.shutdown()

// swissknife core domain lifecycle
suspend fun Stoppable.shutdown()
suspend fun <T> nonCancellable(block: suspend CoroutineScope.() -> T): T

// swissknife pulsar utils
fun PulsarClient.shutdown()

// swissknife sql reactive utils (replaces DatabaseClient.close())
fun DatabaseClient.shutdown()

// pillar prometheus micrometer registry
fun MeterRegistry.shutdown()

// swissknife service/http domain
val Iterable<ServiceModule>.httpEndpoints: Set<Endpoint>
context(openApi: OpenApiProvider)
val ModuleHost.httpEndpoints: Set<Endpoint>

// pillar, OpenAPI conventions (exact module to choose, see open points)
val OpenApiProvider.Companion.WithStandardLocation: OpenApiProvider
```

`Stoppable.shutdown()` behaviour: log "Stopping" at info under the receiver's logger, call `stop()`, log "Stopped", on `CancellationException` rethrow, on any other `Exception` log "Failed to stop" at error with the exception and swallow. The foreign-type `shutdown()` extensions do the same around `close()`. `modules.start()` starts in name order and logs each started module; a start failure propagates and aborts startup, as today. `modules.shutdown()` shuts down in reverse name order; per-module failure reporting comes from `Stoppable.shutdown()`.

Module factory target shape, example:

```kotlin
context(withLocale: WithDefaultLocale, generator: Generators, propertyNames: MessagePropertyNames, definition: HttpApiDefinition)
fun ModuleHost.depositEventEndpoint(pulsarClient: PulsarClient, serviceInfo: ServiceInfo, environment: Environment): ServiceModule = ...
```

Context parameters stay. They are satisfied by the service's delegations. Only the receiver changes, plus `CoreDataGenerator` to `Generators` in context declarations.

## Order of work

Breaking renames across published artifacts. All consumers are in the table above and publish to Maven Local, so do it as an ordered big bang per library, not deprecation aliases. Do not leave deprecated typealiases behind unless a step below says so.

### Phase 0: baseline

1. Clone or pull swissknife, pillar, modulith-example, element-service-example, examples. Read `CONTEXT.md` in swissknife and pillar, README in modulith-example.
2. Build each repo unmodified (`just build` where available, else `./gradlew build`). Record any pre-existing failures. Do not attribute them to this refactoring later.
3. Confirm Maven Local has swissknife 1.0.85 and pillar 1.0.62, or publish them unmodified first.

### Phase 1: swissknife

One repo, one version bump at the end. Internal order:

1. Logger (D10). Add class-keyed logger cache and default `logger` on `LoggableType`. Check `LoggingNameResolver` output for private classes and companion objects; module implementation classes are private, log names must stay readable. Make `Startable` and `Stoppable` extend `LoggableType`. Verify no diamond conflicts with existing `Loggable` subclasses; a class extending `Loggable` and implementing `Stoppable` must compile with one `logger`.
2. Lifecycle extensions (D6, D7, D9). Add `Stoppable.shutdown()`, `nonCancellable { }`. Delete `IndependentShutdown.kt` and rewrite `IndependentShutdownTests.kt` as shutdown tests: success logs stopping/stopped under receiver class, failure logs and swallows, cancellation rethrows. Delete `stopReportingFailure` and `closeReportingFailure` outright; consumers are fixed in later phases against the new version.
3. `Generators` rename (D1). Rename interface, provider class, files, and every reference inside swissknife. `provider(environment, clock, randomSeed)` becomes `Generators.from(environment, clock, randomSeed)`, keeping parameter names and defaults. Update KDoc and module READMEs that name the type.
4. `ModuleHost` and collection extensions (D4, D8). Add `ModuleHost` to service domain. Add `Iterable<ServiceModule>.start()` and `.shutdown()`. `ServiceModule` keeps its companion object only if something still needs it; otherwise remove it. Check usages before removing.
5. `WebService` implies `ModuleHost` (D5). Update `WebService` interface. Confirm `LocalWebService` still compiles untouched. Check the Gradle dependency from web/service/domain to service/domain exists; add it if missing.
6. Common `httpEndpoints` (D11). Add both extensions to service/http domain. The `ModuleHost` one needs `OpenApiEndpoint` and `OpenApiProvider`; check module dependencies, add what is missing. If the dependency direction is wrong, put the `ModuleHost` extension in the web service domain instead and note why in the commit.
7. Foreign shutdown extensions. `PulsarClient.shutdown()` in pulsar utils. `DatabaseClient.shutdown()` in sql reactive utils, deleting `DatabaseClient.close()`. Check for other `close()` extensions on foreign types in swissknife sql and messaging utils; convert any that service code calls during shutdown.
8. Remove `OpenApiProvider.standard` (D3, swissknife half). Delete `StandardOpenApiProvider.kt`. `LocationBasedOpenApiProvider` stays in swissknife. Consumers get `WithStandardLocation` from pillar in phase 2, so swissknife alone will not satisfy them until pillar publishes. That is expected; consumers update in phases 3 and 4.
9. Build and test swissknife. Bump `currentVersion` in `gradle.properties` (patch bump is the house pattern: 1.0.85 to 1.0.86). Publish to Maven Local (`just publish`).

### Phase 2: pillar

1. Update pillar's swissknife pin to the new version. Build. Fix compile errors from phase 1 renames inside pillar. `CoreDataGenerator` alone is 88 files; this is mechanical. Rename context parameter types and constructor parameters (`coreDataGenerator` to `generators` where the parameter is the composite; leave narrower generator parameters alone).
2. `Conventions` rename (D2). Rename interface and file, update `AcmeConventions` and `ExampleConventions`, update pillar `CONTEXT.md` section that names `CompanyConventions`.
3. `WithStandardLocation` (D3, pillar half). Add the standard-location provider to pillar, delegating to swissknife `LocationBasedOpenApiProvider("api/api.yaml")`. Expose as `OpenApiProvider.Companion.WithStandardLocation`. Choose the module: an existing open-api or conventions module if one fits, else a small new module following pillar module conventions. Also provide the `OpenApiLocationProvider` variant if any consumer used `OpenApiLocationProvider.standard`; grep first.
4. `MeterRegistry.shutdown()` (D6) in prometheus micrometer registry module, next to `prometheusMeterRegistry()`.
5. Build and test pillar. Bump `currentVersion` (1.0.62 to 1.0.63). Publish to Maven Local.

### Phase 3: modulith-example

1. Update catalog pins to the new swissknife and pillar versions.
2. Mechanical renames: `CoreDataGenerator` to `Generators`, `CompanyConventions` to `Conventions`, `OpenApiProvider.standard` to `OpenApiProvider.WithStandardLocation` with the pillar import, `CoreDataGenerator.provider(environment)` to `Generators.from(environment)`, constructor parameters `coreDataGenerators` to `generators`.
3. Module factories: receiver `ServiceModule.Companion` to `ModuleHost` in deposit-event-endpoint, payment-command-endpoint, and account-event-processor implementation files. Context parameter type `CoreDataGenerator` to `Generators`. Module classes delegating `CoreDataGenerator by coreDataGenerator` become `Generators by generators`; rename the constructor parameter to match.
4. `Service.kt` to the target reading above. Delete both private `httpEndpoints` getters. Rename `ensureAllDrivenAdaptersAreAvailable` to `ensureDrivenAdaptersAreReady`. Keep the account event processor TODO comment. Keep `serviceName` explicit in the companion.
5. Test specifications and container tests referencing renamed types: update. `ServiceTestSpecification` references `CompanyConventions`; check what else.
6. Build (`just build`, which also verifies service images). Fix until green.

### Phase 4: element-service-example

Same as phase 3, plus the differences in the next section. Build until green.

### Phase 5: examples and sweep

1. examples repo: update `CoreDataGenerator` usages in the 7 test files, bump pins, build.
2. Grep all five repos for the old names. Zero hits required outside this plan and git history: `CoreDataGenerator`, `CompanyConventions`, `stopReportingFailure`, `closeReportingFailure`, `OpenApiProvider.standard`, `with(ServiceModule)`, `ensureAllDrivenAdaptersAreAvailable`, `DatabaseClient.close` call sites.
3. Update documentation that names renamed types: swissknife and pillar `CONTEXT.md`, module READMEs, modulith-example README if it names them.
4. Delete this plan or mark it done, per the owner's preference at the time. Do not leave it describing work already completed as if pending.

## element-service-example impact

Checked 27 December 2026 against main. It is a near-twin of modulith-example's `Service` with three modules (compliance-plans-viewer, compliance-plan-outputs-manager, http-event-bridge) and one extra driven adapter, a Postgres `DatabaseClient`. Everything in this plan breaks it until phase 4, in the same ways as modulith-example, plus:

- It calls factories with explicit prefix: `ServiceModule.compliancePlansViewer(...)`, `ServiceModule.compliancePlanOutputsManager(...)`, `ServiceModule.httpEventBridge(...)`, and declares `private val modules: Set<ServiceModule>`. After D4 and D5 these become plain calls in `override val modules = setOf(...)`. The three factory files change receiver to `ModuleHost`. Note two factories take `databaseClient` as first parameter; signatures otherwise unchanged.
- Shutdown sequence has one extra step: `closeReportingFailure("SQL client") { sqlClient.value.close() }`, using `sollecitom.libs.swissknife.sql.reactive.utils.close`. Target: `sqlClient.value.shutdown()` via the new `DatabaseClient.shutdown()` extension, and the old `close()` extension is deleted in phase 1. Order in target sequence: main adapter, modules, health adapter, Pulsar client, SQL client, meter registry. Preserve the current relative order of the three closes: Pulsar, SQL, meter registry.
- `ensureAllDrivenAdaptersAreAvailable` checks SQL and Pulsar readiness. Rename only; semantics unchanged.
- `CoreDataGenerator` is the big one: 114 files, 248 hits. Mechanical, but budget for it. Context parameters in module implementations and application code included.
- It has the same two private `httpEndpoints` getters. Delete both, use the common extension.
- Test specification files exist (`ServiceTestSpecification`, `ModulesTestSpecification`, container and process-based tests). Expect renamed-type references there. Container tests may need Docker; if they cannot run in the agent environment, say so explicitly in the final report instead of silently skipping.
- It has an `IMPROVEMENTS.md` at repo root. Check whether it references any renamed type or the shutdown wrappers; update if so.
- No usage of `LoggableType` directly. D10 reaches it only through base interfaces. Verify log output names for its private module classes after phase 1, same check as modulith.

Nothing in element-service-example blocks the plan. It needs the same treatment, in the same release train, or it stops compiling against the new library versions. It pins exact versions, so it keeps building against 1.0.85 / 1.0.62 until its pins are bumped in phase 4. There is no partial-adoption state where it must change early.

## Risks and open points

- Logger name resolution for private classes. `LoggingNameResolver` returns the fully qualified class name. Private module classes will log under names like `...DepositEventEndpointModule`. Acceptable, but verify readability and check for `$` synthetic suffixes from lambdas or anonymous objects capturing the receiver. If names are ugly, fix the resolver, not the call sites.
- Diamond `logger` implementations. Classes extending `Loggable` and implementing `Stoppable` or `Startable` after D10: confirm one `logger` wins without explicit overrides everywhere. If conflicts appear, resolve in the base interfaces, not per class.
- `ModuleHost` placement and dependencies. Service domain is the natural home. `WebService` implying it adds a web/service/domain to service/domain dependency. The `ModuleHost.httpEndpoints` extension needs OpenAPI types; if that creates a cycle, move that one extension to web service domain.
- `WithStandardLocation` module choice in pillar. No existing module is an obvious home. Follow pillar module conventions; a small dedicated module is acceptable. Keep the `api/api.yaml` path exactly as is; services ship that resource from their contracts modules.
- Binary and source compatibility are intentionally broken. Maven Local only, exact version pins, all consumers known. Do not add typealiases or deprecated shims to soften it; they would linger.
- Start failure behaviour is unchanged: first failure aborts startup, already-started modules are not rolled back (D20). Do not add rollback in this refactoring.
- Driven-adapters derivation decided as D22, set not list.
- Shutdown hang behaviour changes: `nonCancellable` means a hanging `stop()` hangs shutdown instead of being cancelled by a caller timeout. Accepted decision. Note it in the swissknife commit message.
- Container and process-based tests in both services may be slow or need Docker and Pulsar/Postgres testcontainers. Run what the environment supports and report exactly what ran.

## Definition of done

- All five repos build green on the new library versions, with test results reported honestly, including anything skipped and why.
- Grep sweep in phase 5 returns zero old-name hits outside this plan and history.
- Both `Service` classes match the target reading, allowing for element's extra SQL client and module list.
- No `close()` calls remain in either service's shutdown sequence. No try/finally around shutdown steps. No component name labels passed to stop functions.
- Log lines from a service start/stop cycle show stopping/stopped per component under the component's own class name, plus the `--Service started--` / `--Service stopped--` bookends.
- Library versions bumped and published to Maven Local; consumer catalogs pin the new versions.
- Documentation naming renamed types updated, including both `CONTEXT.md` files.
