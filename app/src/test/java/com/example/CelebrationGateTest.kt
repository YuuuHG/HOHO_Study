package com.example

import com.example.ui.screens.shouldStartGoalCelebration
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrationGateTest {
    @Test
    fun appEntryStartsCelebrationWhenGoalIsReached() {
        assertTrue(
            shouldStartGoalCelebration(
                goalReached = true,
                isHome = true,
                wasHome = false,
                isRunning = false,
                firstDailyGoal = false,
            )
        )
    }

    @Test
    fun returningHomeDoesNotRestartRunningCelebration() {
        assertFalse(
            shouldStartGoalCelebration(
                goalReached = true,
                isHome = true,
                wasHome = false,
                isRunning = true,
                firstDailyGoal = false,
            )
        )
    }

    @Test
    fun returningHomeAfterCelebrationFinishesStartsNextCycle() {
        assertTrue(
            shouldStartGoalCelebration(
                goalReached = true,
                isHome = true,
                wasHome = false,
                isRunning = false,
                firstDailyGoal = false,
            )
        )
    }

    @Test
    fun leavingHomeNeverStartsCelebration() {
        assertFalse(
            shouldStartGoalCelebration(
                goalReached = true,
                isHome = false,
                wasHome = true,
                isRunning = false,
                firstDailyGoal = false,
            )
        )
    }
}
