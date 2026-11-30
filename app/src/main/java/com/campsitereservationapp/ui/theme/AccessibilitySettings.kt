/**
 * Purpose: accessibility settings (colour blind mode, text size, UI size) and
 * where they are saved.
 *
 * Design rationale: settings live in SharedPreferences on the device; colour
 * getters in Color.kt read [ColorBlindPalette] so every screen switches at once.
 *
 * Outstanding issues: settings are per device, not per account.
 */
package com.campsitereservationapp.ui.theme

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User accessibility settings
 * @property colorBlind
 * @property textScale
 * @property uiScale
 */

data class AccessibilitySettings(
    val colorBlind: Boolean = false,
    val textScale: Float = 1f,
    val uiScale: Float = 1f,
)

/**
 * Colorblind is either on or off
 */

object ColorBlindPalette {
    var enabled by mutableStateOf(false)
}

/**
 * Picks color or colour blind safe when mode is on
 *
 * Citation: Claude Opus 5.5 (Anthropic), via Claude Code, accessed Nov 30, 2026; filled in the empty @param and @return tags.
 *
 * @param normal the colour to use normally
 * @param colorBlind the colour blind safe replacement
 * @return [colorBlind] while colour blind mode is on, otherwise [normal]
 */
fun cb(normal: Color, colorBlind: Color): Color =
    if (ColorBlindPalette.enabled) colorBlind else normal


/**
 * Saves and loads [AccessibilitySettings] on the device.
 *
 * **Purpose:** keeps the text size, UI size and color blind choices between launches.
 *
 * **Design rationale:** plain SharedPreferences, so no new libraries are needed.
 * One shared instance, so the settings screen and the app root see the same values.
 *
 * **Outstanding issues:** settings are per device, not per account.
 */

class AccessibilityRepository private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("accessibility", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        AccessibilitySettings(
            colorBlind = prefs.getBoolean(KEY_COLOR_BLIND, false),
            textScale = prefs.getFloat(KEY_TEXT, 1f),
            uiScale = prefs.getFloat(KEY_UI, 1f),
        )
    )
    val settings: StateFlow<AccessibilitySettings> = _settings.asStateFlow()

    init {
        ColorBlindPalette.enabled = _settings.value.colorBlind
    }

    fun setColorBlind(on: Boolean) {
        prefs.edit().putBoolean(KEY_COLOR_BLIND, on).apply()
        ColorBlindPalette.enabled = on
        _settings.value = _settings.value.copy(colorBlind = on)
    }

    /** Sets the text size multiplier. */
    fun setTextScale(scale: Float) {
        prefs.edit().putFloat(KEY_TEXT, scale).apply()
        _settings.value = _settings.value.copy(textScale = scale)
    }

    /** Sets the button and component size multiplier. */
    fun setUiScale(scale: Float) {
        prefs.edit().putFloat(KEY_UI, scale).apply()
        _settings.value = _settings.value.copy(uiScale = scale)
    }
    companion object {
        private const val KEY_COLOR_BLIND = "colorBlind"
        private const val KEY_TEXT = "textScale"
        private const val KEY_UI = "uiScale"

        @Volatile
        private var instance: AccessibilityRepository? = null

        /** Returns the one shared repository, creating it on first use. */
        fun get(context: Context): AccessibilityRepository =
            instance ?: synchronized(this) {
                instance ?: AccessibilityRepository(context.applicationContext).also { instance = it }
            }
    }
}