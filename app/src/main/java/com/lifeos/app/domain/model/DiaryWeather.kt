package com.lifeos.app.domain.model

/**
 * Real-time weather state machine used across Home and Diary screens.
 *
 * Backed by the key-free Open-Meteo public forecast endpoint when location
 * permission and network connectivity are available, and always renders honest
 * [Unavailable] states rather than fabricating a temperature or condition.
 */
sealed interface DiaryWeather {

    /** A real live reading observed from Open-Meteo or another real weather source. */
    data class Available(
        val temperatureCelsius: Double,
        val condition: String,
        val observedAtEpochMillis: Long
    ) : DiaryWeather

    /** Why no reading can be shown right now. [reason] drives honest user-facing copy. */
    data class Unavailable(val reason: UnavailableReason) : DiaryWeather

    enum class UnavailableReason {
        /** No location was ever attached, so there is nothing to look up. */
        NO_LOCATION,

        /** The user has not granted location permission. */
        PERMISSION_DENIED,

        /** Permission was denied permanently; only Settings can undo it. */
        PERMISSION_PERMANENTLY_DENIED,

        /** Location providers are off, or no fix could be obtained. */
        LOCATION_UNAVAILABLE,

        /** The device is offline or the weather endpoint could not be reached. */
        NETWORK_UNAVAILABLE,

        /** Explicit offline-only source (used in tests or offline configurations). */
        NO_SOURCE_OFFLINE_ONLY
    }
}

/** True when a real reading exists (i.e. the UI may show a temperature). */
val DiaryWeather.hasReading: Boolean get() = this is DiaryWeather.Available
