package com.example.mindjar.features.home.domain.model

data class EmotionRecord(
    val id: Long,
    val emotion: EmotionType,
    val cause: String,
    val note: String,
    val createdAt: Long
)
