package dev.ollin.core.model

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ConnectorIdTest {
    @Test fun `accepts category-dot-name ids`() {
        assertEquals("serverless.cf-workers", ConnectorId("serverless.cf-workers").value)
    }

    @Test fun `rejects ids without a category prefix`() {
        assertFailsWith<IllegalArgumentException> { ConnectorId("Workers") }
    }
}
