package com.deepholistics.deepvitals.data.remote.api

import com.deepholistics.deepvitals.data.remote.dto.AIResponse
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Url

data class AIRequest(
    val model: String = "claude-sonnet-4-6",
    val max_tokens: Int = 1024,
    val system: String? = null,
    val messages: List<AIMessageDto>
)

data class AIMessageDto(
    val role: String,
    val content: JsonElement
)

fun textContent(text: String): JsonElement {
    return JsonPrimitive(text)
}

fun imageContent(base64: String, prompt: String): JsonElement {
    val array = JsonArray()
    
    val imageBlock = JsonObject()
    imageBlock.addProperty("type", "image")
    val source = JsonObject()
    source.addProperty("type", "base64")
    source.addProperty("media_type", "image/jpeg")
    source.addProperty("data", base64)
    imageBlock.add("source", source)
    array.add(imageBlock)
    
    val textBlock = JsonObject()
    textBlock.addProperty("type", "text")
    textBlock.addProperty("text", prompt)
    array.add(textBlock)
    
    return array
}

data class AIContentBlock(
    val type: String = "text",
    val text: String = ""
)

interface DeepVitalsApi {
    @POST("https://api.anthropic.com/v1/messages")
    suspend fun sendMessage(
        @Header("x-api-key") apiKey: String,
        @Header("anthropic-version") version: String = "2023-06-01",
        @Header("Content-Type") contentType: String = "application/json",
        @Body request: AIRequest
    ): AIResponse

    @GET
    suspend fun searchUSDA(
        @Url url: String = "https://api.nal.usda.gov/fdc/v1/foods/search",
        @Query("query") query: String,
        @Query("api_key") apiKey: String
    ): okhttp3.ResponseBody

    @GET
    suspend fun searchOpenFoodFacts(
        @Url url: String = "https://world.openfoodfacts.org/cgi/search.pl",
        @Query("search_terms") searchTerms: String,
        @Query("json") json: Int = 1
    ): okhttp3.ResponseBody
}
