package dev.jj.thinkfirst

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GateTest {
    private val mindful = setOf("video")
    private val minute = 60_000L

    @Test fun pausesOnlyChosenApps() {
        val gate = Gate()
        assertTrue(gate.onFront("video", 0, mindful))
        assertFalse(gate.onFront("maps", 0, mindful))
    }

    @Test fun stayingHoldsAcrossLeavingAndComingBack() {
        val gate = Gate()
        gate.stay("video", 5, 0)
        assertFalse(gate.onFront("video", 1, mindful))
        gate.onFront("home", minute, mindful)
        assertFalse(gate.onFront("video", 2 * minute, mindful))
        assertTrue(gate.onFront("video", 5 * minute, mindful))
    }

    @Test fun timeRunningOutOnlyMattersInFront() {
        val gate = Gate()
        gate.stay("video", 5, 0)
        gate.onFront("video", 0, mindful)
        assertFalse(gate.frontIsDue(4 * minute, mindful))
        assertTrue(gate.frontIsDue(5 * minute, mindful))
        gate.onFront("home", 5 * minute, mindful)
        assertFalse(gate.frontIsDue(6 * minute, mindful))
    }

    @Test fun leavingMakesTheNextOpeningFresh() {
        val gate = Gate()
        gate.stay("video", 5, 0)
        gate.leave("video")
        assertNull(gate.timeLeft("video", 0))
        assertTrue(gate.onFront("video", 1, mindful))
    }

    @Test fun checkInsSurviveSavingAndBadLinesAreSkipped() {
        val c = CheckIn(12, "video", Feeling.BORED, 5)
        assertEquals(c, CheckIn.parse(c.line()))
        assertNull(CheckIn.parse(""))
        assertNull(CheckIn.parse("1\tvideo\tGONE\t5"))
    }

    @Test fun noticingCountsRecentFeelingsAndLeaving() {
        val all = listOf(
            CheckIn(1, "video", Feeling.SAD, 0),
            CheckIn(10, "video", Feeling.TIRED, 5),
            CheckIn(11, "video", Feeling.BORED, 0),
            CheckIn(12, "video", Feeling.BORED, 10),
        )
        assertEquals(listOf(Noticed(Feeling.BORED, 2, 1), Noticed(Feeling.TIRED, 1, 0)), notice(all, since = 10))
    }

    @Test fun minutesStayTidyAndNeverEmpty() {
        assertEquals(listOf(2, 5, 30), Minutes.parse("30,5, 2,5,999,0,x"))
        assertNull(Minutes.parse(""))
        assertNull(Minutes.parse(null))
        assertEquals(listOf(5, 7, 10), Minutes.toggle(listOf(5, 10), 7))
        assertEquals(listOf(10), Minutes.toggle(listOf(5, 10), 5))
        assertEquals(listOf(5), Minutes.toggle(listOf(5), 5))
        val six = listOf(1, 2, 3, 5, 10, 15)
        assertEquals(six, Minutes.toggle(six, 20))
    }
}
