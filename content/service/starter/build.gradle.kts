plugins {
    id("sollecitom.kotlin-wiring-conventions")
    id("sollecitom.jib-docker-build-conventions")
}

import sollecitom.plugins.conventions.task.jib.JibDockerBuildConvention

dependencies {
    implementation(libs.swissknife.configuration.http4k)
    implementation(libs.swissknife.configuration.domain)
    implementation(libs.swissknife.logging.standard.configuration)
    api(libs.pillar.acme.conventions)
    api(libs.swissknife.service.domain)
    api(libs.swissknife.service.http.domain)
    api(libs.swissknife.core.utils)
    implementation(libs.swissknife.logger.core)
    api(projects.configuration)
    api(libs.swissknife.web.service.domain)
    api(projects.contractsHttp)
    api(libs.pillar.messaging.conventions)

    implementation(libs.pillar.acme.business.domain)
    implementation(libs.pillar.service.logging)
    implementation(libs.pillar.prometheus.micrometer.registry)
    implementation(libs.swissknife.micrometer.utils)
    implementation(libs.pillar.openapi.conventions)
    implementation(libs.swissknife.pulsar.utils)
    implementation(libs.swissknife.kotlin.extensions)
    implementation(libs.swissknife.kotlin.failure.policy)
    implementation(libs.pillar.web.api.utils)
    implementation(libs.swissknife.opentelemetry.core)
    implementation(libs.swissknife.opentelemetry.exporter.oltp)

    implementation(projects.modulesDepositEventEndpointModuleImplementation)
    implementation(projects.modulesPaymentCommandEndpointModuleImplementation)

    // The no-broker contract test of what the Pulsar adapter reaches inside Pulsar's client, on the service's own classpath.
    testImplementation(libs.swissknife.pulsar.test.utils)
    testImplementation(libs.swissknife.test.utils)
}

val serviceName = "modulith-example-service"
val dockerRemoteRepository = rootProject.extra["dockerRemoteRepository"] as String
val dockerBaseImageParam = rootProject.extra["dockerBaseImageParam"] as String
@Suppress("UNCHECKED_CAST")
val gitCommitHash = rootProject.extra["gitCommitHash"] as Provider<String>
val mainAppPort = "8081"
val healthAppPort = "8082"
val tmpVolume = "/tmp"
val maxRamPercentage = "70.000000"

configure<JibDockerBuildConvention.Extension> {
    serviceImageName = "$dockerRemoteRepository/$serviceName"
    starterClassFullyQualifiedName = "sollecitom.services.modulith_example.service.starter.StarterKt"
    dockerBaseImage = dockerBaseImageParam
    reproducibleBuild = true
    volumes = listOf(tmpVolume)
    // Lazy, so git runs only when an image is built, never while configuring: its output would key the configuration cache.
    tags = gitCommitHash.map(::listOf)
    jvmFlags = listOf(
        // Capture heap dump + JVM fatal-error log to the writable /tmp volume, then exit so the orchestrator restarts cleanly.
        "-XX:+HeapDumpOnOutOfMemoryError",
        "-XX:HeapDumpPath=$tmpVolume",
        "-XX:+ExitOnOutOfMemoryError",
        "-XX:ErrorFile=$tmpVolume/hs_err_pid%p.log",
        // Heap sizing for containers.
        "-XX:MaxRAMPercentage=$maxRamPercentage",
        // Pulsar's receive queues hold up to their messages' size in direct memory; capped, so it can't outgrow the container. Past the cap Pulsar falls back to heap, but
        // Jetty, which serves the health probes, doesn't: a backlog of large messages can fail the probes and restart the service, with the backlog still there.
        "-XX:MaxDirectMemorySize=512m",
        // Low-latency GC (generational ZGC on JDK 25+).
        "-XX:+UseZGC",
        // Smaller object headers (JDK 25+), so the same heap holds more.
        "-XX:+UseCompactObjectHeaders",
        // Keep stack traces for hot, repeated exceptions in production logs.
        "-XX:-OmitStackTraceInFastThrow"
    )
    environment = mutableMapOf(
        "SERVICE_PORT" to mainAppPort,
        "HEALTH_PORT" to healthAppPort
    )
}