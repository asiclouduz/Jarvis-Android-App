package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TextApiResponse(
    @Json(name = "status") val status: String? = null,
    @Json(name = "ai") val ai: String? = null,
    @Json(name = "model") val model: String? = null,
    @Json(name = "prompt") val prompt: String? = null,
    @Json(name = "response") val response: String? = null,
    @Json(name = "timestamp") val timestamp: String? = null,
    @Json(name = "processing_time") val processingTime: String? = null
)
