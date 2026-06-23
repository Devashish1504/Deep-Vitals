package com.deepholistics.deepvitals.data.remote.dto

import com.deepholistics.deepvitals.data.remote.api.AIContentBlock

data class AIResponse(
    val id: String = "",
    val type: String = "",
    val role: String = "",
    val content: List<AIContentBlock> = emptyList(),
    val model: String = "",
    val stop_reason: String? = null
) {
    fun getText(): String = content.firstOrNull { it.type == "text" }?.text ?: ""
}
