package dev.ollin.core.limits

import org.junit.Test
import java.util.Locale
import kotlin.test.assertEquals

class CountdownTest {
    private val tr = Locale.forLanguageTag("tr")
    private val en = Locale.ENGLISH

    @Test fun `more than a day shows days and hours`() {
        val minutes = (16 * 24 + 4) * 60L + 59
        assertEquals("16 g 4 sa", Countdown.format(minutes, tr))
        assertEquals("16d 4h", Countdown.format(minutes, en))
    }

    @Test fun `less than a day shows hours and minutes`() {
        assertEquals("4 sa 12 dk", Countdown.format(4 * 60L + 12, tr))
        assertEquals("4h 12m", Countdown.format(4 * 60L + 12, en))
    }

    @Test fun `less than an hour shows minutes`() {
        assertEquals("12 dk", Countdown.format(12, tr))
        assertEquals("12m", Countdown.format(12, en))
    }

    @Test fun `exactly one day`() {
        assertEquals("1 g 0 sa", Countdown.format(24 * 60L, tr))
    }

    @Test fun `negative values clamp to zero`() {
        assertEquals("0 dk", Countdown.format(-5, tr))
    }
}
