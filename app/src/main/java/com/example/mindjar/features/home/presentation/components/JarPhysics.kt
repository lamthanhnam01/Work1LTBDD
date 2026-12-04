package com.example.mindjar.features.home.presentation.components

import com.example.mindjar.features.home.domain.model.EmotionRecord
import com.example.mindjar.features.home.domain.model.EmotionType
import kotlin.math.sqrt

/** Distances are measured in jar widths, from the top left of the glass. */
internal class JarPhysics(private val height: Float, private val radius: Float) {
    private class Bead(
        val emotion: EmotionType,
        val recordId: Long,
        var x: Float,
        var y: Float,
        var velocityX: Float = 0f,
        var velocityY: Float = 0f
    )

    data class Position(val emotion: EmotionType, val x: Float, val y: Float)

    private class Wall(val x: Float, val y: Float, val normalX: Float, val normalY: Float)

    val bottomBend = minOf(.18f, height * .30f)
    private val wallPadding = minOf(.008f, radius * .10f)
    private val motionScale = minOf(1f, height)
    private val bounceThreshold = -.25f * motionScale
    private val walls = buildWalls()
    private val beads = mutableListOf<Bead>()
    private var initialized = false
    private var remainingTime = 0f
    private var accumulatedTime = 0f
    private var shakeDirection = 1f

    val isMoving: Boolean get() = remainingTime > 0f

    fun positions(): List<Position> = beads.map { Position(it.emotion, it.x, it.y) }

    fun updateRecords(records: List<EmotionRecord>) {
        if (records.isEmpty()) {
            beads.clear()
            stop()
            initialized = true
            return
        }
        if (!initialized) {
            val startingBeads = records.map { Bead(it.emotion, it.id, 0f, 0f) }
            var index = 0
            var row = 0
            while (index < startingBeads.size) {
                val columns = if (row % 2 == 0) 4 else 3
                val count = minOf(columns, startingBeads.size - index)
                repeat(count) { column ->
                    val bead = startingBeads[index++]
                    bead.x = .5f + (column - (count - 1) / 2f) * radius * 2.02f
                    bead.y = height - radius * (1.3f + row * 1.85f)
                    beads.add(bead)
                }
                row++
            }
            repeat(150) { step() }
            stop()
            initialized = true
            return
        }

        val visibleIds = records.mapTo(mutableSetOf()) { it.id }
        val removed = beads.removeAll { it.recordId !in visibleIds }
        val existingIds = beads.mapTo(mutableSetOf()) { it.recordId }
        val newRecords = records.filter { it.id !in existingIds }
        newRecords.forEachIndexed { index, record ->
            val side = (record.id and 7L).toInt() - 3.5f
            val entryX = if (newRecords.size == 1) .5f + side * .027f else .36f + (index % 3) * .14f
            beads.add(
                Bead(
                    record.emotion, record.id, entryX, radius + wallPadding,
                    side * .11f * motionScale, .22f * motionScale
                )
            )
        }
        if (removed || newRecords.isNotEmpty()) remainingTime = 2.5f
    }

    fun shake() {
        if (beads.isEmpty()) return
        shakeDirection = -shakeDirection
        beads.forEachIndexed { index, bead ->
            bead.velocityX = shakeDirection * (.55f + (index % 4) * .22f) * motionScale
            bead.velocityY = -(.45f + (index % 3) * .35f + bead.y * .30f) * motionScale
        }
        remainingTime = 2f
    }

    fun advance(seconds: Float) {
        accumulatedTime += seconds.coerceIn(0f, .05f)
        while (accumulatedTime >= timeStep && isMoving) {
            step()
            accumulatedTime -= timeStep
            remainingTime -= timeStep
        }
        if (!isMoving) stop()
    }

    private fun step() {
        for (bead in beads) {
            bead.velocityX *= .997f
            bead.velocityY = (bead.velocityY + 5.5f * motionScale * timeStep) * .997f
            bead.x += bead.velocityX * timeStep
            bead.y += bead.velocityY * timeStep
        }
        repeat(5) {
            for (first in beads.indices) {
                for (second in first + 1 until beads.size) {
                    collide(beads[first], beads[second])
                }
            }
            for (bead in beads) collideWithWalls(bead)
        }
    }

    private fun collide(first: Bead, second: Bead) {
        val dx = second.x - first.x
        val dy = second.y - first.y
        val distanceSquared = dx * dx + dy * dy
        val diameter = radius * 2f
        if (distanceSquared >= diameter * diameter) return

        val distance = sqrt(distanceSquared)
        val normalX = if (distance > .0001f) dx / distance else 1f
        val normalY = if (distance > .0001f) dy / distance else 0f
        val correction = (diameter - distance) * .5f
        first.x -= normalX * correction
        first.y -= normalY * correction
        second.x += normalX * correction
        second.y += normalY * correction

        val closingSpeed = (second.velocityX - first.velocityX) * normalX +
            (second.velocityY - first.velocityY) * normalY
        if (closingSpeed >= 0f) return

        val bounce = if (closingSpeed < bounceThreshold) .45f else 0f
        val impulse = -(1f + bounce) * closingSpeed * .5f
        first.velocityX -= impulse * normalX
        first.velocityY -= impulse * normalY
        second.velocityX += impulse * normalX
        second.velocityY += impulse * normalY
    }

    private fun collideWithWalls(bead: Bead) {
        for (wall in walls) {
            val distance = (bead.x - wall.x) * wall.normalX + (bead.y - wall.y) * wall.normalY
            val overlap = radius + wallPadding - distance
            if (overlap <= 0f) continue

            bead.x += overlap * wall.normalX
            bead.y += overlap * wall.normalY
            val speed = bead.velocityX * wall.normalX + bead.velocityY * wall.normalY
            if (speed >= 0f) continue

            val bounce = if (speed < bounceThreshold) .40f else 0f
            bead.velocityX = (bead.velocityX - (1f + bounce) * speed * wall.normalX) * .86f
            bead.velocityY = (bead.velocityY - (1f + bounce) * speed * wall.normalY) * .86f
        }
    }

    private fun stop() {
        remainingTime = 0f
        accumulatedTime = 0f
        for (bead in beads) {
            bead.velocityX = 0f
            bead.velocityY = 0f
        }
    }

    private fun buildWalls(): List<Wall> {
        // Chords inside the glass outline keep the beads within the rounded corners.
        val rightSide = listOf(
            .71f to 0f,
            .852f to height * .022f,
            .941f to height * .078f,
            .986f to height * .152f,
            1f to height * .23f,
            1f to height - bottomBend,
            .973f to height - bottomBend * .444f,
            .890f to height - bottomBend * .111f,
            .81f to height
        )
        val outline = rightSide + rightSide.asReversed().map { (x, y) -> 1f - x to y }
        return outline.mapIndexed { index, (x, y) ->
            val (nextX, nextY) = outline[(index + 1) % outline.size]
            val dx = nextX - x
            val dy = nextY - y
            val length = sqrt(dx * dx + dy * dy)
            Wall(x, y, -dy / length, dx / length)
        }
    }

    private companion object {
        const val timeStep = 1f / 120f
    }
}
