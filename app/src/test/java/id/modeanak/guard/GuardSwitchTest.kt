package id.modeanak.guard

import org.junit.Assert.assertEquals
import org.junit.Test

class GuardSwitchTest {
    private val me = "id.modeanak/id.modeanak.guard.GuardService"
    private val talkback = "com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService"

    @Test
    fun enableAddsOnlyOnceAndKeepsOtherServices() {
        assertEquals(me, GuardSwitch.mergeServices(null, me, true))
        assertEquals(me, GuardSwitch.mergeServices("", me, true))
        assertEquals("$talkback:$me", GuardSwitch.mergeServices(talkback, me, true))
        assertEquals("$talkback:$me", GuardSwitch.mergeServices("$me:$talkback", me, true))
        // Bentuk pendek dari sistem dianggap layanan yang sama.
        assertEquals("$talkback:$me", GuardSwitch.mergeServices("id.modeanak/.guard.GuardService:$talkback", me, true))
    }

    @Test
    fun disableRemovesOnlyModeAnak() {
        assertEquals(talkback, GuardSwitch.mergeServices("$me:$talkback", me, false))
        assertEquals(talkback, GuardSwitch.mergeServices("$talkback:id.modeanak/.guard.GuardService", me, false))
        assertEquals("", GuardSwitch.mergeServices(me, me, false))
        assertEquals(talkback, GuardSwitch.mergeServices(talkback, me, false))
    }
}
