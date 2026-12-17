plugins {
    id("sollecitom.kotlin-wiring-conventions")
}

dependencies {
    implementation(libs.swissknife.configuration.http4k)
    implementation(libs.swissknife.configuration.domain)
    implementation(libs.swissknife.logging.standard.configuration)
}
