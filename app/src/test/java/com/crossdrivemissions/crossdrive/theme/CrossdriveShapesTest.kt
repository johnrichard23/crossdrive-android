package com.crossdrivemissions.crossdrive.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class CrossdriveShapesTest {
    @Test
    fun `material extraLarge shape uses card radius rather than pill radius`() {
        val radius = CrossdriveRadius()

        val shapes = radius.toMaterialShapes()

        assertEquals(RoundedCornerShape(radius.card), shapes.extraLarge)
        assertNotEquals(RoundedCornerShape(radius.pill), shapes.extraLarge)
    }
}
