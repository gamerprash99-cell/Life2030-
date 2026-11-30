package com.lifeos.app.core.ai

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File

sealed interface TranscriptionResult {
    data class Success(val text: String) : TranscriptionResult
    data class Error(val message: String) : TranscriptionResult
}

/**
 * Transcribes recorded microphone audio.
 *
 * Firebase AI Logic (`gemini-3.5-transcribe`) is not configured in this repository
 * (no `google-services.json`), so transcription is unavailable and returns an
 * [Error] result. The [AudioTranscriber] interface and UI are preserved; swap in a
 * real Firebase-backed implementation once a Firebase project is wired up.
 */
class FirebaseAudioTranscriptionService : AudioTranscriber {

    override suspend fun transcribe(filePath: String, mimeType: String = "audio/mp4"): TranscriptionResult {
        return try {
            val file = withContext(Dispatchers.IO) { File(filePath) }
            if (!file.exists() || !file.isFile) {
                throw IllegalStateException("Audio recording file could not be found on this device.")
            }
            TranscriptionResult.Error("Audio transcription is unavailable — Firebase AI Logic is not configured in this build.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Audio transcription failed", e)
            TranscriptionResult.Error(e.localizedMessage ?: "Audio transcription failed. Please try again.")
        }
    }

    companion object {
        private const val TAG = "AudioTranscription"
    }
}

/** Contract for transcribing a recorded audio file. */
interface AudioTranscriber {
    suspend fun transcribe(filePath: String, mimeType: String = "audio/mp4"): TranscriptionResult
}
