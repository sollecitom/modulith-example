package sollecitom.services.modulith_example.service.starter

import kotlinx.coroutines.runBlocking
import sollecitom.libs.pillar.acme.conventions.Conventions
import sollecitom.libs.pillar.acme.conventions.ExampleConventions
import sollecitom.libs.pillar.openapi.conventions.WithStandardLocation
import sollecitom.libs.pillar.prometheus.micrometer.prometheusMeterRegistry
import sollecitom.libs.pillar.service.logging.logServiceStarted
import sollecitom.libs.pillar.service.logging.logServiceStopped
import sollecitom.libs.pillar.web.api.utils.api.EndpointHttpDrivingAdapter
import sollecitom.libs.pillar.web.api.utils.api.create
import sollecitom.libs.swissknife.configuration.domain.Environment
import sollecitom.libs.swissknife.core.domain.lifecycle.LifecycleManager
import sollecitom.libs.swissknife.core.domain.lifecycle.shutdown
import sollecitom.libs.swissknife.core.domain.lifecycle.standard
import sollecitom.libs.swissknife.core.domain.text.Name
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.core.utils.from
import sollecitom.libs.swissknife.logger.core.loggable.Loggable
import sollecitom.libs.swissknife.micrometer.utils.shutdown
import sollecitom.libs.swissknife.openapi.provider.provider.OpenApiProvider
import sollecitom.libs.swissknife.pulsar.utils.newClient
import sollecitom.libs.swissknife.pulsar.utils.shutdown
import sollecitom.libs.swissknife.pulsar.utils.withReadinessCheck
import sollecitom.libs.swissknife.readiness.domain.ifFailed
import sollecitom.libs.swissknife.service.domain.ModuleHost
import sollecitom.libs.swissknife.service.domain.ServiceInfo
import sollecitom.libs.swissknife.service.domain.ServiceModule
import sollecitom.libs.swissknife.service.domain.checkStartupReadiness
import sollecitom.libs.swissknife.service.domain.fromEnvironment
import sollecitom.libs.swissknife.service.domain.shutdown
import sollecitom.libs.swissknife.service.domain.start
import sollecitom.libs.swissknife.service.http.domain.httpEndpoints
import sollecitom.libs.swissknife.web.api.utils.api.HealthHttpDrivingAdapter
import sollecitom.libs.swissknife.web.api.utils.api.create
import sollecitom.libs.swissknife.web.service.domain.WebInterface
import sollecitom.libs.swissknife.web.service.domain.WebService
import sollecitom.services.modulith_example.configuration.ServiceProperties
import sollecitom.services.modulith_example.modules.deposit_event_endpoint.module.implementation.depositEventEndpoint
import sollecitom.services.modulith_example.modules.payment_command_endpoint.module.implementation.paymentCommandEndpoint

fun WebService.Companion.modulithExample(environment: Environment, generators: Generators = Generators.from(environment)): WebService = Service(environment, generators)

private class Service(private val environment: Environment, generators: Generators) :
    WebService,
    ModuleHost,
    Generators by generators,
    Conventions by ExampleConventions,
    ServiceInfo by ServiceInfo.fromEnvironment(environment, serviceName),
    LifecycleManager by LifecycleManager.standard,
    OpenApiProvider by OpenApiProvider.WithStandardLocation {

    //    private val openTelemetry = OpenTelemetryModule.withOpenTelemetryEndpointUrl(endpointUrl = openTelemetryEndpointUrl(environment)) // TODO finish this when you have time
    private val meterRegistry = prometheusMeterRegistry()
    private val pulsarClient = ServiceProperties.pulsar.newClient(environment).withReadinessCheck()
    private val drivenAdapters = setOf(pulsarClient)

    override val modules: Set<ServiceModule>
    private val healthHttpDrivingAdapter: HealthHttpDrivingAdapter
    private val mainHttpDrivingAdapter: EndpointHttpDrivingAdapter

    init {
        // The modules and HTTP driving adapters read their settings as they're built, so a refusal there stops the clients already built instead of leaving them running.
        try {
            modules = setOf( // TODO add account event processor when ready
                depositEventEndpoint(pulsarClient.value, environment),
                paymentCommandEndpoint(pulsarClient.value, environment),
            )
            healthHttpDrivingAdapter = HealthHttpDrivingAdapter.create(environment = environment, meterRegistry = meterRegistry, checks = drivenAdapters)
            mainHttpDrivingAdapter = EndpointHttpDrivingAdapter.create(endpoints = httpEndpoints, environment = environment, meterRegistry = meterRegistry)
        } catch (refusal: Exception) {
            runCatching {
                runBlocking {
                    stopAll {
                        pulsarClient.shutdown()
                        meterRegistry.shutdown()
                    }
                }
            }.exceptionOrNull()?.let(refusal::addSuppressed)
            throw refusal
        }
    }

    override val webInterface by lazy { WebInterface.local(port = mainHttpDrivingAdapter.port, healthPort = healthHttpDrivingAdapter.port) }

    override suspend fun start() {

        ensureDrivenAdaptersAreReady()
        modules.start()
        mainHttpDrivingAdapter.start()
        healthHttpDrivingAdapter.start()
        logServiceStarted()
    }

    override suspend fun stop() {

        stopAll {
            mainHttpDrivingAdapter.shutdown()
            modules.shutdown()
            healthHttpDrivingAdapter.shutdown()
            pulsarClient.shutdown()
            meterRegistry.shutdown()
        }
        logServiceStopped()
    }

    private suspend fun ensureDrivenAdaptersAreReady() = drivenAdapters.checkStartupReadiness(environment).ifFailed { error(it.reason) }

    private companion object : Loggable() {

        val serviceName = Name("modulith-example-service")
    }
}
