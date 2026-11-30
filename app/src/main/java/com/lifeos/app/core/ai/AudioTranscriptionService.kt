package com.lifeos.app.core.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

sealed interface TranscriptionResult {
    data class Success(val text: String) : TranscriptionResult
    data class Error(val message: String) : TranscriptionResult
}

interface AudioTranscriber {
    suspend fun transcribe(filePath: String, mimeType: String = "audio/mp4"): TranscriptionResult
}

/**
 * Transcribes recorded microphone audio using Firebase AI Logic (`Firebase.ai`)
 * with model `gemini-3.5-transcribe`.
 *
 * Uses lazy model initialization, enforces the 20 MB inline payload limit, applies
 * a 60-second inference timeout, rethrows cooperative cancellation, and surfaces
 * real error messages directly to callers.
 */
class FirebaseAudioTranscriptionService : AudioTranscriber {

    private val model by lazy {
        Firebase.ai.generativeModel(MODEL_NAME)
    }

    override suspend fun transcribe(filePath: String, mimeType: String): TranscriptionResult {
        return try {
            val audioBytes = withContext(Dispatchers.IO) {
                val file = File(filePath)
                if (!file.exists() || !file.isFile) {
                    throw IllegalStateException("Audio recording file could not be found on this device.")
                }
                val size = file.length()
                if (size <= 0L) {
                    throw IllegalStateException("Audio recording is empty. Try recording again.")
                }
                if (size > MAX_INLINE_AUDIO_BYTES) {
                    throw IllegalStateException("Recording exceeds the 20 MB limit for transcription.")
                }
                file.readBytes()
            }

            val response = withTimeout(TRANSCRIPTION_TIMEOUT_MS) {
                model.generateContent(
                    content {
                        inlineData(audioBytes, mimeType)
                        text(TRANSCRIPTION_PROMPT)
                    }
                )
            }

            val transcript = response.text?.trim()
            if (!transcript.isNullOrBlank()) {
                TranscriptionResult.Success(transcript)
            } else {
                TranscriptionResult.Error("No speech was detected in this recording.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Audio transcription timed out after 60s", e)
            TranscriptionResult.Error("Transcription timed out after 60 seconds. Check your connection and try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI audio transcription failed", e)
            TranscriptionResult.Error(e.localizedMessage ?: "Audio transcription failed. Please try again.")
        }
    }

    companion object {
        private const val TAG = "AudioTranscription"
        const val MODEL_NAME = "gemini-3.5-transcribe"
        private const val TRANSCRIPTION_TIMEOUT_MS = 60_000L
        private const val MAX_INLINE_AUDIO_BYTES = 20L * 1024L * 1024L
        private const val TRANSCRIPTION_PROMPT =
            "Transcribe the spoken audio accurately with natural punctuation and capitalization. " +
                "Return only the verbatim transcript without commentary, timestamps, or speaker labels unless multiple speakers are clearly present."
    }
}
