package dev.ollin.core.model

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UsageLevelTest {
    @Test fun `thresholds at 80 and 95 percent`() {
        assertEquals(UsageLevel.NORMAL, UsageLevel.of(79.9))
        assertEquals(UsageLevel.WARNING, UsageLevel.of(80.0))
        assertEquals(UsageLevel.WARNING, UsageLevel.of(94.99))
        assertEquals(UsageLevel.CRITICAL, UsageLevel.of(95.0))
        assertEquals(UsageLevel.CRITICAL, UsageLevel.of(130.0))
        assertEquals(UsageLevel.UNKNOWN, UsageLevel.of(null))
    }

    @Test fun `percent needs both value and a positive limit`() {
        assertEquals(64.0, usagePercent(320.0, 500.0))
        assertNull(usagePercent(null, 500.0))
        assertNull(usagePercent(1.0, null))
        assertNull(usagePercent(1.0, 0.0))
    }
}
