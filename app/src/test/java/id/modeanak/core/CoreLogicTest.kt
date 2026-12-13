package id.modeanak.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {
    @Test
    fun pinHashVerifies() {
        val salt = PinHasher.newSalt()
        val h = PinHasher.hash("1234", salt)
        assertTrue(PinHasher.verify("1234", salt, h))
        assertFalse(PinHasher.verify("1235", salt, h))
        assertFalse(PinHasher.verify("1234", PinHasher.newSalt(), h))
    }

    @Test
    fun pinValidation() {
        assertTrue(PinHasher.isValidPin("0000"))
        assertTrue(PinHasher.isValidPin("123456"))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("1234567"))
        assertFalse(PinHasher.isValidPin("12a4"))
    }

    @Test
    fun remainingText() {
        assertEquals("30 menit", TimeText.remaining(30 * 60_000L))
        assertEquals("2 menit", TimeText.remaining(61_000L))
        assertEquals("1 menit", TimeText.remaining(60_000L))
        assertEquals("59 detik", TimeText.remaining(58_100L))
        assertEquals("0 detik", TimeText.remaining(-5L))
        assertEquals("1 jam 30 menit", TimeText.remaining(90 * 60_000L))
    }

    @Test
    fun minutesLabel() {
        assertEquals("45 menit", TimeText.minutesLabel(45))
        assertEquals("1 jam", TimeText.minutesLabel(60))
        assertEquals("2 jam 15 menit", TimeText.minutesLabel(135))
    }

    @Test
    fun extendFromNowWhenAlreadyExpired() {
        val now = 1_000_000L
        assertEquals(now + 15 * 60_000L, SessionMath.endAfterExtend(now, now - 50_000L, 15))
        assertEquals(now + 70_000L + 15 * 60_000L, SessionMath.endAfterExtend(now, now + 70_000L, 15))
    }

    @Test
    fun warningsForRemainingTime() {
        assertEquals(Pair(false, false), SessionMath.warnedFor(30 * 60_000L))
        assertEquals(Pair(true, false), SessionMath.warnedFor(5 * 60_000L))
        assertEquals(Pair(true, true), SessionMath.warnedFor(30_000L))
    }

    @Test
    fun dnsProviderFallback() {
        assertEquals("adguard_family", DnsProviders.byId("tidak-ada").id)
        assertEquals(listOf("1.1.1.3", "1.0.0.3"), DnsProviders.byId("cloudflare_family").servers)
    }
}
