package com.focuslock.app

import com.focuslock.app.restrict.RestrictionManager
import com.focuslock.app.service.BlockMonitor
import com.focuslock.app.service.BlockMonitor.Decision
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class BlockMonitorTest {

    private val harness = Harness()
    private val monitor = BlockMonitor(
        isActivity = { _, className -> className.endsWith("Activity") },
        isExempt = { it == "phone" }
    )

    @Before
    fun selectApps() {
        harness.store.blockedApps = setOf("social", "phone")
    }

    private fun open(packageName: String, className: String = "MainActivity") =
        monitor.onWindowChanged(packageName, className)

    @Test
    fun `blocks a selected app without free time`() {
        assertEquals(Decision.Block("social"), open("social"))
    }

    @Test
    fun `ignores apps that are not selected or are exempt`() {
        assertEquals(Decision.Idle, open("notes"))
        assertEquals(Decision.Idle, open("phone"))
    }

    @Test
    fun `schedules a recheck while the free window is open`() {
        RestrictionManager.recordWin("dice")

        assertEquals(Decision.RecheckIn(5_000), open("social"))
        harness.now += 10 * 60_000L - 2_000
        assertEquals(Decision.RecheckIn(2_000), monitor.onRecheck())
    }

    @Test
    fun `blocks the app still in front when the free window expires`() {
        RestrictionManager.recordWin("dice")
        open("social")

        harness.advanceMinutes(10)

        assertEquals(Decision.Block("social"), monitor.onRecheck())
    }

    @Test
    fun `keyboard or shade windows do not replace the app in front`() {
        RestrictionManager.recordWin("dice")
        open("social")

        assertEquals(Decision.Unchanged, open("keyboard", "SoftInputWindow"))
        harness.advanceMinutes(10)

        assertEquals(Decision.Block("social"), monitor.onRecheck())
    }

    @Test
    fun `does not block after the user has left the app`() {
        RestrictionManager.recordWin("dice")
        open("social")
        open("launcher")

        harness.advanceMinutes(10)

        assertEquals(Decision.Idle, monitor.onRecheck())
    }

    @Test
    fun `a selected app is tracked even from a non activity window`() {
        RestrictionManager.recordWin("dice")
        open("launcher")

        assertEquals(Decision.RecheckIn(5_000), open("social", "FrameLayout"))
    }

    @Test
    fun `recheck before any window event does nothing`() {
        assertEquals(Decision.Idle, monitor.onRecheck())
    }
}
