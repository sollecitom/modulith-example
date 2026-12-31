plugins {
    alias(libs.plugins.sollecitom.dependency.update.conventions)
    alias(libs.plugins.sollecitom.aggregate.test.metrics.conventions)
    alias(libs.plugins.sollecitom.kotlin.library.conventions) apply false
    alias(libs.plugins.sollecitom.jib.docker.build.conventions) apply false
    alias(libs.plugins.sollecitom.container.based.service.test.conventions) apply false
    alias(libs.plugins.sollecitom.security.scan.conventions) apply false
}

// The commit image tags name, or none outside a git repository. Lazy, so git runs only when a task reads it, never while configuring.
val gitCommit = providers.exec {
    commandLine("git", "rev-parse", "HEAD")
    isIgnoreExitValue = true
}
extra["gitCommitHash"] = gitCommit.result.zip(gitCommit.standardOutput.asText) { result, output -> output.trim().takeIf { result.exitValue == 0 } }
extra["dockerRemoteRepository"] = findProperty("dockerRemoteRepository") ?: "ghcr.io/sollecitom"
// The Java image every service image builds on, pinned by the workspace update on the JDK version in gradle/gradle-daemon-jvm.properties.
extra["dockerBaseImageParam"] = findProperty("dockerBaseImageParam") ?: error("dockerBaseImageParam is missing from gradle.properties: the services' Java image is pinned there, on the JDK version")
