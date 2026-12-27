package sollecitom.services.modulith_example.shared.correlation.logging.test.utils

import assertk.Assert
import assertk.assertThat
import assertk.assertions.isNotEmpty
import assertk.assertions.isNotNull
import org.json.JSONObject
import sollecitom.libs.pillar.json.serialization.correlation.core.context.jsonSerde
import sollecitom.libs.swissknife.correlation.core.domain.context.InvocationContext
import sollecitom.libs.swissknife.correlation.core.test.utils.context.wasForkedFrom
import sollecitom.libs.swissknife.logger.core.LogEntry

/**
 * Asserts that there are entries, and that each was logged within an invocation context forked from [invocationContext].
 * It reads captured log entries, as pillar's `haveContextForkedFrom` reads log lines, and belongs beside it in pillar's correlation logging test utilities.
 */
fun Assert<List<LogEntry>>.haveContextForkedFrom(invocationContext: InvocationContext<*>) = given { entries ->

    assertThat(entries).isNotEmpty()
    entries.forEach { entry ->
        assertThat(entry.invocationContext()).isNotNull().wasForkedFrom(invocationContext)
    }
}

private fun LogEntry.invocationContext() = context[INVOCATION_CONTEXT_KEY]?.let(::JSONObject)?.let(InvocationContext.jsonSerde::deserialize)

// The key the invocation context is logged under, as swissknife's correlation logging utilities name it in `InvocationContext.toLoggingContext`.
private const val INVOCATION_CONTEXT_KEY = "invocation"
