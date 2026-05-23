package com.example.gemini

import com.example.BuildConfig
import com.example.engine.Position
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>,
    @Json(name = "role") val role: String? = null
)

@JsonClass(generateAdapter = true)
data class ResponseFormatSchema(
    @Json(name = "type") val type: String,
    @Json(name = "properties") val properties: Map<String, SchemaField>? = null,
    @Json(name = "required") val required: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class SchemaField(
    @Json(name = "type") val type: String,
    @Json(name = "description") val description: String? = null
)

@JsonClass(generateAdapter = true)
data class ResponseFormat(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "responseSchema") val responseSchema: ResponseFormatSchema? = null
)

@JsonClass(generateAdapter = true)
data class GenerationConfig(
    @Json(name = "responseMimeType") val responseMimeType: String? = null,
    @Json(name = "responseSchema") val responseSchema: ResponseFormatSchema? = null,
    @Json(name = "temperature") val temperature: Float? = null
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>,
    @Json(name = "generationConfig") val generationConfig: GenerationConfig? = null,
    @Json(name = "systemInstruction") val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponseCandidate(
    @Json(name = "content") val content: GeminiContent
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiResponseCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiChessResult(
    @Json(name = "selectedMoveIndex") val selectedMoveIndex: Int,
    @Json(name = "comment") val comment: String
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun getChessMove(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = com.squareup.moshi.Moshi.Builder()
        .add(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
        .build()

    val api: GeminiApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApi::class.java)
    }

    // Helper to request moves & banter from Gemini
    suspend fun getGeminiMoveAndBanter(
        boardRepresentation: String,
        legalMoves: List<Pair<Position, Position>>,
        historyExcerpt: String,
        apiKey: String = BuildConfig.GEMINI_API_KEY
    ): GeminiChessResult? {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return null
        }

        val legalMovesSerialized = legalMoves.mapIndexed { index, pair ->
            "Index $index: ${pair.first.algebraic()} to ${pair.second.algebraic()}"
        }.joinToString("\n")

        val prompt = """
            Current chess board state:
            $boardRepresentation
            
            Game move history so far:
            $historyExcerpt
            
            Here are all legal moves you can make:
            $legalMovesSerialized
            
            Select the absolute best strategic index from 0 to ${legalMoves.size - 1} and write a witty, slightly playful commentary message (in character) about your choice or the opponent's strategy.
        """.trimIndent()

        val systemInstruction = """
            You are 'Gemini Chess Master', an intellectual, highly strategic, and slightly sassy AI chess grandmaster.
            Analyze the board, select a valid index from the provided legal move indices, and generate a comment.
            You must output JSON format matching:
            {
               "selectedMoveIndex": <INTEGER>,
               "comment": "<STRING>"
            }
        """.trimIndent()

        // Configure Structured JSON output Scheme
        val schema = ResponseFormatSchema(
            type = "OBJECT",
            properties = mapOf(
                "selectedMoveIndex" to SchemaField("INTEGER", "The index of the selected move from the legal move list."),
                "comment" to SchemaField("STRING", "A witty commentary message about the move decision.")
            ),
            required = listOf("selectedMoveIndex", "comment")
        )

        val request = GeminiRequest(
            contents = listOf(
                GeminiContent(parts = listOf(GeminiPart(prompt)))
            ),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(systemInstruction))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                responseSchema = schema,
                temperature = 0.7f
            )
        )

        return try {
            val response = api.getChessMove(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                val adapter = moshi.adapter(GeminiChessResult::class.java)
                adapter.fromJson(jsonText)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
