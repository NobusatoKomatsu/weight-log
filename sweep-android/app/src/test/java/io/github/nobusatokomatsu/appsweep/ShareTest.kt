package io.github.nobusatokomatsu.appsweep

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareTest {
    @Test fun countsDownToZero() =
        assertEquals(listOf(5, 4, 3, 2, 1, 0), (0..5).map { sharesLeft(it) })

    @Test fun staysZeroAfterGoal() = assertEquals(0, sharesLeft(SHARE_GOAL + 3))

    @Test fun neverAsksForMoreThanGoal() = assertEquals(SHARE_GOAL, sharesLeft(-1))
}
