plugins {
    id("sollecitom.kotlin-test-support-conventions")
    id("sollecitom.security-scan-conventions")
}

import sollecitom.plugins.conventions.task.security.scan.SecurityScanConvention
import sollecitom.plugins.conventions.task.security.scan.securityScanImplementation

configure<SecurityScanConvention.Extension> {
    starterModuleName = projects.serviceStarter.name
    imageName = "${rootProject.extra["dockerRemoteRepository"]}/modulith-example-service"
}

dependencies {
    securityScanImplementation(libs.swissknife.security.scan)

    "securityScanRuntimeOnly"(projects.sharedTestLogging)
}
