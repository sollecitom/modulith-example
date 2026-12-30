# Modulith Example

A modular monolith to act as template for Kotlin services.

The planned refactoring of the service shape, across swissknife, pillar, this template, and element-service-example, is documented in [docs/service-shape-refactoring-plan.md](docs/service-shape-refactoring-plan.md).

## Service shape

The service is assembled in `content/service/starter`. Its callers, the starter and the service tests, only ever see a `WebService`, created with `WebService.modulithExample(environment, halter)`; the class behind it is private. The starter builds the process's one halter, `ProcessHalter.fromEnvironment(environment)`, and the service hands it every fatal failure, from its HTTP servers and its processors; in-process tests pass a `RecordingProcessHalter` and fail any test that halted.

- The class puts its capabilities in scope once, by delegation in its header: the generators, the company conventions, the instance's identity (`ServiceInfo`), the lifecycle manager and the OpenAPI definition. Module factories and the service's log bookends take what they need from that context.
- It declares its modules as a set. Each module's factory extends `ModuleHost`, so it's offered only where a service declares its modules, and takes the environment, as any module may read its configuration from there.
- It declares its driven adapters as a set, from which both the health checks and the readiness check at start-up derive.
- `start()` fails fast: it checks the driven adapters are ready, then starts the modules and the HTTP driving adapters.
- `stop()` is one `stopAll { … }`, each component's `shutdown()` one step in it. Every step runs even when an earlier one fails, each is logged under its component's name, and the failures are thrown together at the end, so a component left running never goes unnoticed. The service logs that it stopped only after `stopAll` returns, so a failed shutdown never reads as a clean one.

Tests never change process-wide state, such as the logging configuration or the standard output, because tests run in parallel. Each test JVM configures logging once, before any test runs, through swissknife's `logging-standard-test-configuration`, which every test source set gets at runtime from swissknife's `test-utils`, directly or through a module that carries it, such as `security-scan`. The standard logging environment variables still override its levels and format. A test checking what was logged captures its logger's entries with `withCapturedLogs`.

## Settings

The service reads these settings, each named here by its environment variable.

- `SERVICE_PORT` and `HEALTH_PORT` - the ports of the HTTP server for the application endpoints, and of the one for the health, readiness and metrics endpoints.
  - Mandatory.
  - `0` picks a free port.

- `INSTANCE_NODE_NAME` - the name of this instance, unique among the service's instances and kept across restarts; it is the instance's id in the service's identity.
  - Mandatory.

- `REQUEST_BODY_MAX_SIZE` - the largest request body the application endpoints read, plain or once decompressed.
  - Optional.
  - The value is a size with its binary unit (`B`, `KiB`, `MiB`, `GiB`), from `1B` to just under 2 GiB; a bare number is refused.
  - The default value is `1MiB`.
  - A larger body is answered `413` before any handler reads it, as is a gzipped body that decompresses to more; it bounds each request, not all of them together.

- `PULSAR_BROKER_URL` - the URL of the Apache Pulsar broker.
  - Mandatory.
  - Example value: `pulsar://localhost:6650`.

- `PULSAR_CONNECTION_TIMEOUT` and `PULSAR_OPERATION_TIMEOUT` - how long the Pulsar client waits for a connection, and for an operation such as creating a producer, sending a message or looking up a topic.
  - Optional.
  - The values are durations with their unit, from `1ms` to `Int.MAX_VALUE` milliseconds, `30s` each by default.
  - An unknown key under `pulsar.` is reported at start-up, the earlier `PULSAR_LOOKUP_TIMEOUT` and `pulsar.configuration.<name>` included: Pulsar's v5 client has nothing to give them to.

- `PULSAR_CONSUMER_HAND_OVER_LIMIT` - how long a consumer's subscribe may be refused as busy, because another instance still holds the segment, before it warns in its log.
  - Optional.
  - The value is a duration with its unit, from `1ms` to `Int.MAX_VALUE` milliseconds, `2m` by default; follow the broker's consumer session grace period.

- `PULSAR_MESSAGE_SIZE_LIMIT` - the largest value the service's producers send, before compression. Its consumers accept up to the larger of it and the broker's `maxMessageSize`, from any producer, so lowering it doesn't lower their memory unless every producer on the service's topics keeps to it.
  - Optional.
  - The value is a size with its binary unit, from `1B` to `1GiB`, `5MiB` by default, the broker's default limit. Raise it together with every broker's `maxMessageSize`, brokers first.

- `STARTUP_READINESS_TIMEOUT` - how long the service waits at start-up for its driven adapters, the clients of the systems it depends on, to report ready, and then, once its modules have started, for their own checks, such as each message consumer's first subscribe, before it refuses to start. Each wait has the whole timeout, so start-up can take up to twice it before the service refuses, and a refused start halts the process, so no module it started runs on. Keep it above `PULSAR_OPERATION_TIMEOUT`, so a slow topic lookup can finish.
  - Optional.
  - The value is a duration with its unit, from `1ms` to `Int.MAX_VALUE` milliseconds.
  - The default value is `30s`.

- `HEALTH_READINESS_TIMEOUT` - how long each of the `/readiness` endpoint's checks may take; they run at once, so a readiness request takes about this long at most.
  - Optional.
  - The value is a duration with its unit, from `1ms` to `Int.MAX_VALUE` milliseconds.
  - The default value is `5s`.
  - Notes:
    - Keep it below the readiness probe's timeout.

- `LOGGING_LEVEL_DEFAULT`, `LOGGING_LEVELS` and `LOGGING_FORMAT` - the level loggers log from, per-logger overrides of it (such as `org.eclipse.jetty=INFO`, where each key is a logger-name prefix and the longest matching key wins), and whether log lines are `plain` text or `json`.
  - Optional.
  - The defaults are `INFO`, overrides quietening some third-party loggers, and `plain`. Levels match in any case.
  - An empty or unknown level, or an unknown format, is refused at start-up.

- `MODULES_PAYMENT_COMMAND_ENDPOINT_PROCESSING_TIMEOUT` (`modules.payment-command-endpoint.processing.timeout`) - how long a send-payment request waits for its payment to be processed.
  - Optional.
  - The value is a duration with its unit, from `1ms` to `Int.MAX_VALUE` milliseconds.
  - The default value is `10s`.
  - Any other key under `modules.payment-command-endpoint` is refused at start-up.

- `RANDOM_SEED` - a number seeding random data generation, which makes ids and key material predictable; for tests only.
  - Optional.

The shutdown grace period (`SHUTDOWN_GRACE_PERIOD`) and the event-processing retry delays (`EVENT_PROCESSING_RETRY_INITIAL_DELAY` and `EVENT_PROCESSING_RETRY_MAXIMUM_DELAY`) arrive with the account event processor, which the service doesn't run yet.

## Scenario

The service showcases a banking application. In this much simplified example:

- Account holders can initiate payments to other account holders.
    - These are rejected if the sender doesn't have enough balance.

- The system can receive external events that inform it of deposits made by an account holder.

- Account holders can read their current balance and the history of their transactions.

In all cases, operations are only allowed when performed by the relevant party e.g., when the user owns the source account of a `send-payment` command, or when the user owns the account of the `get-transaction-history` query.

## Modules

This example uses modules to keep adding functionality without increasing the cognitive load too much.

### Types

There are different module types, which are the archetypes for every sort of component in an event-driven architecture.

#### Command Endpoint

- Receives commands from outside the system, typically over a push-based protocol e.g., HTTP or gRPC.
- Publishes the received commands as events, so that the system can react to them.
- Awaits for the processing result of a command, typically via NATS, and then returns it to its client synchronously.

#### Query Endpoint

- Processes queries from clients outside the system, typically over a push-based protocol e.g., HTTP or gRPC.
- Materializes the relevant events in views that project the needed state for the queries.
- Returns this projected state whenever a query is requested.

#### Event Endpoint

- Receives events from outside the system, typically over a push-based protocol e.g., HTTP or gRPC.
- These events are facts happened outside the system, are of interest, and cannot be rejected, as they're not commands. Examples include webhooks from external systems e.g., Stripe, etc.
- Publishes these received events, so that the system can react to them.

#### Event Processor

- Processes events by applying business logic.
- Publishes other events in reaction to the events being processed. These successor events can indicate a successful or a failed processing result.
- Aggregates relevant events into projected state, if necessary, to help with the processing.

#### Event Sink

- Reacts to events by communicating to other systems.
- These can include updating data lakes, bridging with external systems, and notifying clients via webhooks.

### List

#### Done

##### Payment Command Endpoint

- A [command endpoint](#command-endpoint) that accepts `send-payment` commands over HTTP, and publishes them.
- If the command is rejected, the endpoint informs the client.
- How long a request waits for its payment to be processed is a setting, described under “Settings”.

##### Deposit Event Endpoint

- An [event endpoint](#event-endpoint) that accepts `deposit` events over HTTP, and publishes them.

##### Account Event Processor

- Built, but not yet wired into the service: `Service.kt` doesn't declare it among its modules.
- An [event processor](#event-processor) that processes all the events for an account, and publishes the results of the processing.
- If the current balance wouldn't cover a payment, the `send-payment` command is rejected.
- If the target account is equal to the source account, the `send-payment` command is rejected.
- If the source account doesn't belong to the caller's customer, the `send-payment` command is rejected.

#### To Do

##### Transaction History Query Endpoint

- Aggregates the transaction history for an account.
- Returns the paginated transaction history for an account, over HTTP.

##### Current Balance Query Endpoint

- Projects the current balance from the transaction history.
- Returns the current balance for an account, over HTTP.

##### Tinybird Event Sink

- Adds the events to a Tinybird instance.
- (I'm still unsure whether this is worth it, so only maybe)

## SDKs

### To Do

The following example SDKs in Kotlin are planned.

#### Account Holder SDK

This SDK allows a client to perform the operations an account holder can do, including the `send-payment` command, and the `get-current-balance` and `get-transaction-history` queries.

#### Deposits SDK

This SDK allows a client to inform the system of a deposit that happened on an account.