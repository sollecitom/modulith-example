plugins {
    id("sollecitom.kotlin-test-support-conventions")
}

dependencies {
    api(libs.swissknife.logger.core)
    api(libs.swissknife.correlation.core.domain)
    api(libs.swissknife.test.utils)

    implementation(libs.swissknife.correlation.core.test.utils)
    implementation(libs.swissknife.json.utils)
    implementation(libs.pillar.json.serialization.correlation.core)
}
