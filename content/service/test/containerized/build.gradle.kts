plugins {
    id("sollecitom.kotlin-test-support-conventions")
    id("sollecitom.container-based-service-test-conventions")
}

import sollecitom.plugins.conventions.task.container.test.ContainerBasedServiceTestConvention
import sollecitom.plugins.conventions.task.container.test.containerBasedServiceTestImplementation

configure<ContainerBasedServiceTestConvention.Extension> {
    starterModuleName = projects.serviceStarter.name
}

dependencies {
    containerBasedServiceTestImplementation(libs.pillar.acme.conventions)
    containerBasedServiceTestImplementation(libs.swissknife.configuration.domain)
    containerBasedServiceTestImplementation(libs.swissknife.logging.standard.configuration)
    containerBasedServiceTestImplementation(projects.serviceTestSpecification)
    containerBasedServiceTestImplementation(projects.serviceStarter)
    containerBasedServiceTestImplementation(projects.configuration)
    containerBasedServiceTestImplementation(libs.swissknife.test.containers.utils)
    containerBasedServiceTestImplementation(libs.swissknife.core.test.utils)
    containerBasedServiceTestImplementation(libs.pillar.acme.business.domain)
    containerBasedServiceTestImplementation(libs.pillar.messaging.conventions)
    containerBasedServiceTestImplementation(libs.pillar.web.api.test.utils)

    "containerBasedServiceTestRuntimeOnly"(projects.sharedTestLogging)
}
