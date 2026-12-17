plugins {
    id("sollecitom.kotlin-shared-adapter-conventions")
}

dependencies {
    api(libs.swissknife.nats.client)
    api(libs.swissknife.core.utils)
    api(libs.swissknife.correlation.core.domain)
}