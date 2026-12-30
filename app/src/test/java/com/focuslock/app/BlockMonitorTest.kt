package com.focuslock.app

import com.focuslock.app.restrict.RestrictionManager
import com.focuslock.app.service.BlockMonitor
import com.focuslock.app.service.BlockMonitor.Decision
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class BlockMonitorTest {

    private val harness = Harness()
    private var screenInUse = true
    private val monitor = BlockMonitor(
        isActivity = { _, className -> className.endsWith("Activity") },
        isExempt = { it == "phone" },
        isScreenInUse = { screenInUse }
    )

    @Before
    fun selectApps() {
        harness.store.blockedApps = setOf("social", "phone")
    }

    private fun open(packageName: String, className: String = "MainActivity") =
        monitor.onWindowChanged(packageName, className)

    private fun balance() = RestrictionManager.balanceMillis()

    private fun tickAfter(seconds: Int): Decision {
        harness.advanceSeconds(seconds)
        return monitor.onRecheck()
    }

    @Test
    fun `blocks a selected app with an empty balance`() {
        RestrictionManager.spend(minutes(30))

        assertEquals(Decision.Block("social"), open("social"))
    }

    @Test
    fun `time is spent only inside selected apps`() {
        open("social")
        tickAfter(5)
        harness.advanceSeconds(3)
        open("notes")
        harness.advanceSeconds(600)
        open("phone")
        tickAfter(5)

        assertEquals(minutes(30) - 8_000, balance())
    }

    @Test
    fun `blocks the app in front when the balance runs out`() {
        RestrictionManager.spend(minutes(30) - 2_000)

        assertEquals(Decision.RecheckIn(2_000), open("social"))

        assertEquals(Decision.Block("social"), tickAfter(2))
    }

    @Test
    fun `screen off is not charged`() {
        open("social")
        screenInUse = false
        tickAfter(5)
        screenInUse = true
        tickAfter(600)

        assertEquals(minutes(30), balance())
    }

    @Test
    fun `a stalled recheck cannot drain the balance`() {
        open("social")

        tickAfter(600)

        assertEquals(minutes(30) - 10_000, balance())
    }

    @Test
    fun `keyboard windows do not stop the clock`() {
        open("social")
        harness.advanceSeconds(2)

        assertEquals(Decision.Unchanged, open("keyboard", "SoftInputWindow"))
        tickAfter(3)

        assertEquals(minutes(30) - 5_000, balance())
    }

    @Test
    fun `recheck before any window event does nothing`() {
        assertEquals(Decision.Idle, monitor.onRecheck())
    }
}
