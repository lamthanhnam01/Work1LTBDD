package com.example.mindjar.features.home.presentation.components

import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JarPhysicsTest {
    @Test
    fun onlyRealMarblesAppearAndResetStopsAnimation() {
        val jar = JarPhysics(height = 1.2f, radius = .09f)
        jar.updateRecords(emptyList())

        jar.shake()
        assertTrue(jar.positions().isEmpty())
        assertFalse(jar.isMoving)

        jar.updateRecords(listOf(EmotionRecord(1, EmotionType.CALM, "Học tập", "", 1)))
        val startingY = jar.positions().single().y
        jar.advance(.04f)
        assertTrue(jar.positions().single().y > startingY)

        jar.updateRecords(emptyList())
        assertTrue(jar.positions().isEmpty())
        assertFalse(jar.isMoving)
    }
}
