package com.lifeos.app.core.shortcuts

import android.content.Intent

/**
 * Static Android App Shortcuts accessible by long-pressing the LifeOS launcher icon.
 */
private const val SHORTCUT_ACTION_ADD_HABIT = "com.lifeos.app.action.SHORTCUT_ADD_HABIT"
private const val SHORTCUT_ACTION_OPEN_CAMERA = "com.lifeos.app.action.SHORTCUT_OPEN_CAMERA"
private const val SHORTCUT_ACTION_CHECK_TIMELINE = "com.lifeos.app.action.SHORTCUT_CHECK_TIMELINE"

enum class AppShortcut(val action: String) {
    ADD_HABIT(SHORTCUT_ACTION_ADD_HABIT),
    OPEN_CAMERA(SHORTCUT_ACTION_OPEN_CAMERA),
    CHECK_TIMELINE(SHORTCUT_ACTION_CHECK_TIMELINE);

    companion object {
        const val ACTION_ADD_HABIT = SHORTCUT_ACTION_ADD_HABIT
        const val ACTION_OPEN_CAMERA = SHORTCUT_ACTION_OPEN_CAMERA
        const val ACTION_CHECK_TIMELINE = SHORTCUT_ACTION_CHECK_TIMELINE
        const val EXTRA_SHORTCUT_ACTION = "com.lifeos.app.extra.SHORTCUT_ACTION"

        fun fromAction(action: String?): AppShortcut? =
            entries.firstOrNull { it.action == action }

        fun fromIntent(intent: Intent?): AppShortcut? {
            if (intent == null) return null
            return fromAction(intent.action)
                ?: fromAction(intent.getStringExtra(EXTRA_SHORTCUT_ACTION))
        }
    }
}
