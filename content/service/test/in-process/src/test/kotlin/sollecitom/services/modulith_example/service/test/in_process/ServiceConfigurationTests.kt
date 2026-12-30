package sollecitom.services.modulith_example.service.test.in_process

import sollecitom.libs.swissknife.kotlin.failure.policy.catchingFailures
import assertk.all
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isInstanceOf
import assertk.assertions.prop
import assertk.assertions.single
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS
import sollecitom.libs.swissknife.configuration.domain.ConfigurationProblem.OutOfRange
import sollecitom.libs.swissknife.configuration.domain.ConfigurationProblem.UnknownSetting
import sollecitom.libs.swissknife.configuration.domain.ConfigurationRefused
import sollecitom.libs.swissknife.core.test.utils.testProvider
import sollecitom.libs.swissknife.core.utils.Generators
import sollecitom.libs.swissknife.test.utils.assertions.failedThrowing
import sollecitom.libs.swissknife.core.test.utils.lifecycle.RecordingProcessHalter
import sollecitom.libs.swissknife.web.service.domain.WebService
import sollecitom.services.modulith_example.service.starter.modulithExample

@TestInstance(PER_CLASS)
class ServiceConfigurationTests : Generators by Generators.testProvider {

    @Test
    fun `attempting to create the service with an unknown key under the payment command endpoint's settings`() {

        val environment = environmentWith("modules.payment_command_endpoint.processing.timout" to "1s")

        val attempt = catchingFailures { WebService.modulithExample(environment, RecordingProcessHalter()) }

        assertThat(attempt).failedThrowing<ConfigurationRefused>().prop(ConfigurationRefused::problems).containsExactly(UnknownSetting(key = "modules-payment-command-endpoint-processing-timout", root = "modules.payment-command-endpoint"))
    }

    @Test
    fun `attempting to create the service with a payment processing timeout of zero`() {

        val environment = environmentWith("modules.payment_command_endpoint.processing.timeout" to "0s")

        val attempt = catchingFailures { WebService.modulithExample(environment, RecordingProcessHalter()) }

        assertThat(attempt).failedThrowing<ConfigurationRefused>().prop(ConfigurationRefused::problems).single().isInstanceOf<OutOfRange>().all {
            prop(OutOfRange::setting).isEqualTo("modules.payment-command-endpoint.processing.timeout")
            prop(OutOfRange::value).isEqualTo("0s")
        }
    }

    private fun environmentWith(vararg settings: Pair<String, String>) = serviceEnvironment(brokerUrl = UNREACHABLE_BROKER_URL, settings = settings)

    private companion object {
        // Nothing listens on port 1, so creating the service would fail differently if it connected to the broker.
        const val UNREACHABLE_BROKER_URL = "pulsar://localhost:1"
    }
}
