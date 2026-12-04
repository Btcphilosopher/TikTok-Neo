package com.example.data.ai

import android.util.Log
import com.example.data.model.AiSearchResult
import com.example.data.model.StudioAiPackage
import com.example.data.model.UserProfile
import com.example.data.model.VideoPost
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "NeoAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class NeoAiService {

    private val searchSchema = Schema.obj(
        properties = mapOf(
            "matchedIds" to Schema.array(
                items = Schema.string(),
                description = "IDs of videos from the provided catalog matching the user's natural language query"
            ),
            "curatorSummary" to Schema.string(
                description = "Concise 1-2 sentence explanation of why these Chinese Futurist videos match the query"
            )
        )
    )

    private val studioSchema = Schema.obj(
        properties = mapOf(
            "subtitleText" to Schema.string(description = "Refined cinematic video subtitle/narration"),
            "category" to Schema.string(description = "Best matching category: Chinese Futurism, Technology, Architecture, Robotics, Mobility, Fashion, Music, Business, Gaming, or Travel"),
            "hashtags" to Schema.array(items = Schema.string(), description = "4 to 6 high-impact hashtags starting with #"),
            "editingSuggestions" to Schema.string(description = "Concrete AI editing advice for pacing, transitions, and audio sync"),
            "recommendedColorGrade" to Schema.string(description = "One of: Shanghai Dusk, Shenzhen Cyber, Jade Monochrome, Imperial Gold")
        )
    )

    private fun searchConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = searchSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun studioConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = studioSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = searchConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = searchConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryStudioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = studioConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStudioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = studioConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackTextModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun searchVideos(query: String, catalog: List<VideoPost>): Result<AiSearchResult> {
        return try {
            val catalogSummary = catalog.joinToString("\n") { v ->
                "ID=${v.id} | title=${v.title} | category=${v.category} | tags=${v.hashtags.joinToString(",")} | caption=${v.caption}"
            }
            val prompt = """
                You are TikTok Neo's 2035 AI Discovery Engine.
                Match the user's natural language search query against the video catalog below.
                Return matching video IDs ordered by relevance, and a crisp curator summary.
                User query: "$query"
                Catalog:
                $catalogSummary
            """.trimIndent()

            val rawJson = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val json = JSONObject(rawJson)
            val idsArr = json.optJSONArray("matchedIds")
            val matchedIds = if (idsArr != null) {
                (0 until idsArr.length()).mapNotNull { idx -> idsArr.optString(idx).takeIf { it.isNotBlank() } }
            } else emptyList()
            val summary = json.optString("curatorSummary", "Matched videos for \"$query\".")
            Result.success(AiSearchResult(matchedIds, summary))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Search failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateStudioEnhancements(title: String, notes: String, speedPreset: String): Result<StudioAiPackage> {
        return try {
            val prompt = """
                You are TikTok Neo's AI Production Director in 2035 Shanghai.
                Create cinematic subtitles, categorize the clip, suggest hashtags, recommend a color grade, and give concise editing advice.
                Clip title: "$title"
                Creator notes: "$notes"
                Current speed preset: "$speedPreset"
            """.trimIndent()

            val rawJson = runWithFallback(primaryStudioModel, fallbackStudioModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val json = JSONObject(rawJson)
            val tagsArr = json.optJSONArray("hashtags")
            val tags = if (tagsArr != null) {
                (0 until tagsArr.length()).mapNotNull { idx -> tagsArr.optString(idx).takeIf { it.isNotBlank() } }
            } else listOf("#TikTokNeo", "#Futurism", "#4K")

            Result.success(
                StudioAiPackage(
                    subtitleText = json.optString("subtitleText", "Cinematic 4K sequence in 2035 Shanghai."),
                    category = json.optString("category", "Chinese Futurism"),
                    hashtags = tags,
                    editingSuggestions = json.optString("editingSuggestions", "Cut on beat 4 with a 0.4s Cyber Dissolve."),
                    recommendedColorGrade = json.optString("recommendedColorGrade", "Shanghai Dusk")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Studio generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun translateSubtitle(text: String, targetLanguage: String): Result<String> {
        return try {
            val prompt = "Translate this short-form video subtitle cleanly and naturally into $targetLanguage. Return only the translated subtitle text:\n$text"
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString().trim()
            }
            if (result.isBlank()) Result.failure(IllegalStateException("Empty translation response"))
            else Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Translation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateCreatorCoaching(profile: UserProfile, myVideos: List<VideoPost>): Result<String> {
        return try {
            val statsText = myVideos.take(5).joinToString("\n") {
                "- ${it.title} (${it.category}, ${it.qualityLabel}): ${it.viewsCount} views, ${it.likesCount} likes"
            }
            val prompt = """
                You are TikTok Neo's Creator Economy Strategist.
                Give 3 concise, actionable bullet-point growth and monetization recommendations for ${profile.displayName} (${profile.handle}) who has ${profile.followersCount} followers, ${profile.neoCoins} NeoCoins, and estimated revenue $${profile.estimatedRevenueUsd}.
                Recent videos:
                $statsText
            """.trimIndent()

            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString().trim()
            }
            if (result.isBlank()) Result.failure(IllegalStateException("Empty coaching response"))
            else Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Creator coaching failed", e)
            Result.failure(e)
        }
    }
}
