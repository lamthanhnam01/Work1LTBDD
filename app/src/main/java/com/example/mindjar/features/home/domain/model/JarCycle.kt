package com.example.mindjar.features.home.domain.model

import java.util.concurrent.TimeUnit

internal data class JarCycle(val records: List<EmotionRecord>, val resetsAt: Long? = null)

internal fun currentJarCycle(records: List<EmotionRecord>, now: Long): JarCycle {
    val journal = records.filter { it.createdAt <= now }.sortedBy { it.createdAt }
    if (journal.isEmpty()) return JarCycle(emptyList())

    val week = TimeUnit.DAYS.toMillis(7)
    var firstInCycle = 0
    var resetsAt = journal.first().createdAt + week
    for ((index, record) in journal.withIndex()) {
        if (record.createdAt >= resetsAt) {
            firstInCycle = index
            resetsAt = record.createdAt + week
        }
    }
    return if (now < resetsAt) JarCycle(journal.subList(firstInCycle, journal.size), resetsAt)
    else JarCycle(emptyList())
}
