package sollecitom.services.modulith_example.shared.test.logging

import org.junit.platform.launcher.LauncherSession
import org.junit.platform.launcher.LauncherSessionListener
import sollecitom.libs.swissknife.logging.standard.configuration.configureLogging

/**
 * Configures logging once per test JVM, before any test runs, so no test changes the process-wide logging configuration.
 * The JUnit Platform loads it as a service provider wherever this module is on a test runtime classpath. The standard logging environment variables still override its levels and format.
 */
class TestLoggingConfiguration : LauncherSessionListener {

    override fun launcherSessionOpened(session: LauncherSession) {

        configureLogging()
    }
}
