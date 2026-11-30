package com.lifeos.app.core.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Streaming chunk emitted during a Hybrid AI Companion reply.
 */
data class CompanionStreamChunk(
    val accumulatedText: String,
    val isFinished: Boolean,
    val isOfflineFallback: Boolean,
    val detectedCommand: SmartCommand? = null,
    val suggestedHashtags: List<String> = emptyList()
)

/**
 * Structured result from the Diary Writing Co-Pilot (online Gemini or offline fallback).
 */
data class DiaryCopilotSuggestion(
    val hashtags: List<String>,
    val reflectionPrompt: String,
    val continuationSuggestion: String,
    val extractedTasks: List<SmartCommand.CreateTask>,
    val isOfflineFallback: Boolean
)

/**
 * Simple chat turn passed into the Hybrid AI Companion.
 */
data class CompanionTurn(
    val fromUser: Boolean,
    val text: String
)

/**
 * Hybrid AI Companion powered by Firebase AI Logic (`Firebase.ai`, `gemini-3.8-flash`)
 * with an automatic, seamless on-device offline fallback (`OfflineSmartCommandParser`).
 *
 * - Online: streams warm, natural, human-like conversation & structured JSON diary coaching.
 * - Offline / Timeout / Network failure: transparently falls back to instant local parsing
 *   and grounded prompts while surfacing `isOfflineFallback = true` so the user always knows.
 */
class HybridAiCompanionService {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are LifeOS Companion — a warm, grounded, emotionally intelligent human-like friend " +
                        "built into a private personal journal, task, habit, and expense app. " +
                        "Speak naturally and concisely (2–4 crisp sentences unless the user asks for more). " +
                        "Never sound robotic, preachy, or overly formal. No bullet-point essays unless asked. " +
                        "When the user wants to write in their diary, reflect empathetically and offer a gentle " +
                        "follow-up question or 3–5 clean #hashtags. When they ask to remember something or set a " +
                        "task/reminder, acknowledge it naturally and confirm the schedule clearly."
                )
            }
        )
    }

    private val diaryCopilotModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "hashtags" to Schema.array(
                    items = Schema.string(description = "Single lowercase word tag without leading #"),
                    description = "3 to 5 relevant journal hashtags"
                ),
                "reflectionPrompt" to Schema.string(
                    description = "One warm, specific human follow-up question to deepen the diary entry"
                ),
                "continuationSuggestion" to Schema.string(
                    description = "A natural 1 to 2 sentence continuation matching the writer's voice"
                ),
                "actionItems" to Schema.array(
                    items = Schema.string(description = "Short actionable task/reminder phrase if mentioned, else empty"),
                    description = "Optional tasks or reminders mentioned in the diary text"
                )
            ),
            optionalProperties = listOf("actionItems")
        )
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            },
            systemInstruction = content {
                text(
                    "You are a thoughtful, empathetic journal writing co-pilot. Analyze the user's diary draft " +
                        "and return clean JSON with: 3–5 concise lowercase hashtags (no # symbol), one warm " +
                        "human follow-up reflection question, a gentle 1–2 sentence continuation in the writer's " +
                        "own tone, and any explicit tasks or reminders they mentioned wanting to do."
                )
            }
        )
    }

    /**
     * Streams a conversational reply using Gemini 3.8 Flash, automatically falling back
     * to the local offline companion if the network is unavailable or times out.
     */
    fun streamReply(
        history: List<CompanionTurn>,
        userMessage: String,
        localContextSummary: String
    ): Flow<CompanionStreamChunk> = flow {
        val now = LocalDateTime.now()
        val parsed = OfflineSmartCommandParser.parse(userMessage, now)
        val detectedCommand = parsed.takeUnless { it is SmartCommand.AskCompanion }
        val inlineTags = if (userMessage.length >= 25 && detectedCommand == null) {
            OfflineSmartCommandParser.suggestDiaryHashtags(userMessage)
        } else {
            emptyList()
        }

        val accumulated = StringBuilder()
        try {
            val historyContent = history.takeLast(8).map { turn ->
                content(role = if (turn.fromUser) "user" else "model") {
                    text(turn.text)
                }
            }
            val chat = chatModel.startChat(history = historyContent)
            val contextualPrompt = buildString {
                if (localContextSummary.isNotBlank()) {
                    append("[Private local snapshot for context — today is ${LocalDate.now()}: $localContextSummary]\n")
                }
                append(userMessage)
            }

            withTimeout(CHAT_TIMEOUT_MS) {
                chat.sendMessageStream(contextualPrompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(
                            CompanionStreamChunk(
                                accumulatedText = accumulated.toString(),
                                isFinished = false,
                                isOfflineFallback = false,
                                detectedCommand = detectedCommand,
                                suggestedHashtags = inlineTags
                            )
                        )
                    }
                }
            }

            val finalText = accumulated.toString().trim()
            if (finalText.isNotBlank()) {
                emit(
                    CompanionStreamChunk(
                        accumulatedText = finalText,
                        isFinished = true,
                        isOfflineFallback = false,
                        detectedCommand = detectedCommand,
                        suggestedHashtags = inlineTags
                    )
                )
            } else {
                emit(
                    offlineChunk(
                        userMessage = userMessage,
                        localContextSummary = localContextSummary,
                        detectedCommand = detectedCommand,
                        suggestedHashtags = inlineTags
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Companion stream timed out; switching to offline fallback", e)
            emit(
                offlineChunk(
                    userMessage = userMessage,
                    localContextSummary = localContextSummary,
                    detectedCommand = detectedCommand,
                    suggestedHashtags = inlineTags
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Companion online call failed; switching to offline fallback", e)
            emit(
                offlineChunk(
                    userMessage = userMessage,
                    localContextSummary = localContextSummary,
                    detectedCommand = detectedCommand,
                    suggestedHashtags = inlineTags
                )
            )
        }
    }

    /**
     * Analyzes a diary draft for hashtags, reflection prompts, continuation, and
     * actionable tasks — using Gemini structured JSON online and instant offline
     * heuristics when disconnected.
     */
    suspend fun analyzeDiaryDraft(
        title: String,
        body: String,
        moodKey: String?
    ): DiaryCopilotSuggestion {
        val combined = listOf(title.trim(), body.trim()).filter { it.isNotBlank() }.joinToString("\n\n")
        if (combined.isBlank()) {
            return DiaryCopilotSuggestion(
                hashtags = listOf("daily", "reflection", "mindfulness"),
                reflectionPrompt = "What is one small moment from today you don't want to forget?",
                continuationSuggestion = "Today moved quickly, and the moment that stayed with me most was ",
                extractedTasks = emptyList(),
                isOfflineFallback = true
            )
        }

        val now = LocalDateTime.now()
        return try {
            val prompt = buildString {
                append("Diary title: ${title.ifBlank { "(untitled)" }}\n")
                if (!moodKey.isNullOrBlank()) append("Mood: $moodKey\n")
                append("Draft:\n$body")
            }
            val response = withTimeout(COPILOT_TIMEOUT_MS) {
                diaryCopilotModel.generateContent(prompt)
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty co-pilot response")
            val json = JSONObject(rawJson)

            val tagsArray = json.optJSONArray("hashtags")
            val tags = buildList {
                if (tagsArray != null) {
                    for (i in 0 until tagsArray.length()) {
                        val cleaned = tagsArray.optString(i)
                            .trim()
                            .removePrefix("#")
                            .lowercase()
                            .replace(Regex("""[^a-z0-9_]"""), "")
                        if (cleaned.length in 2..20) add(cleaned)
                    }
                }
            }.distinct().ifEmpty { OfflineSmartCommandParser.suggestDiaryHashtags(combined, moodKey) }

            val reflectionPrompt = json.optString("reflectionPrompt").trim()
                .ifBlank { "What felt most meaningful about this moment?" }
            val continuation = json.optString("continuationSuggestion").trim()

            val actionsArray = json.optJSONArray("actionItems")
            val extractedTasks = buildList {
                if (actionsArray != null) {
                    for (i in 0 until actionsArray.length()) {
                        val item = actionsArray.optString(i).trim()
                        if (item.length >= 3) {
                            add(OfflineSmartCommandParser.parseTaskOrReminder(item, now, ZoneId.systemDefault()))
                        }
                    }
                }
            }.take(3)

            DiaryCopilotSuggestion(
                hashtags = tags.take(6),
                reflectionPrompt = reflectionPrompt,
                continuationSuggestion = continuation,
                extractedTasks = extractedTasks,
                isOfflineFallback = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Diary co-pilot online call failed; using offline fallback", e)
            DiaryCopilotSuggestion(
                hashtags = OfflineSmartCommandParser.suggestDiaryHashtags(combined, moodKey),
                reflectionPrompt = "If you read this entry a year from now, what detail would you be glad you wrote down?",
                continuationSuggestion = "Looking back at it now, what stands out most to me is ",
                extractedTasks = OfflineSmartCommandParser.extractTasksFromDiaryText(combined, now),
                isOfflineFallback = true
            )
        }
    }

    private fun offlineChunk(
        userMessage: String,
        localContextSummary: String,
        detectedCommand: SmartCommand?,
        suggestedHashtags: List<String>
    ): CompanionStreamChunk {
        val text = when (detectedCommand) {
            is SmartCommand.CreateTask ->
                "Got it — I've prepared \"${detectedCommand.title}\" below. Tap Save to add it and arm your reminder notification."
            is SmartCommand.LogExpense ->
                "Ready to log ₹${"%.0f".format(detectedCommand.amount)} under ${detectedCommand.category}. Tap Save below to record it."
            else ->
                OfflineSmartCommandParser.buildOfflineCompanionReply(userMessage, localContextSummary)
        }
        return CompanionStreamChunk(
            accumulatedText = text,
            isFinished = true,
            isOfflineFallback = true,
            detectedCommand = detectedCommand,
            suggestedHashtags = suggestedHashtags
        )
    }

    companion object {
        private const val TAG = "HybridAiCompanion"
        const val MODEL_NAME = "gemini-3.8-flash"
        private const val CHAT_TIMEOUT_MS = 45_000L
        private const val COPILOT_TIMEOUT_MS = 35_000L
    }
}
