package com.crossdrivemissions.crossdrive.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class CrossdriveMotionTest {
    @Test
    fun `motion tokens match design system durations when animations are enabled`() {
        val motion = CrossdriveMotion.forReducedMotion(reducedMotion = false)

        assertEquals(120, motion.pressMillis)
        assertEquals(250, motion.enterMillis)
        assertEquals(180, motion.exitMillis)
        assertEquals(400, motion.settleMillis)
    }

    @Test
    fun `motion tokens collapse durations to zero when reduced motion is enabled`() {
        val motion = CrossdriveMotion.forReducedMotion(reducedMotion = true)

        assertEquals(0, motion.pressMillis)
        assertEquals(0, motion.enterMillis)
        assertEquals(0, motion.exitMillis)
        assertEquals(0, motion.settleMillis)
    }
}
