/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune.ui.utils

import android.app.Activity
import android.os.Build
import android.util.Log
import android.view.View
import com.dd3boh.outertune.playback.BatteryUse

/** A foreground window request only. Battery Saver wins over the maximum-rate preference. */
object ScreenRate {
    private const val TAG = "ScreenRate"

    /** Applies [low] to [activity]'s window. */
    fun apply(activity: Activity, low: Boolean, maximum: Boolean = false) {
        val window = activity.window ?: return
        runCatching {
            val attributes = window.attributes
            val previousMode = attributes.preferredDisplayModeId
            val previousRate = attributes.preferredRefreshRate
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) activity.display else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
            if (low && display != null && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val current = display.mode
                val modes = display.supportedModes.map { BatteryUse.ScreenMode(it.modeId, it.physicalWidth, it.physicalHeight, it.refreshRate) }
                val pick = BatteryUse.saverScreenMode(modes, BatteryUse.ScreenMode(current.modeId, current.physicalWidth, current.physicalHeight, current.refreshRate))
                attributes.preferredDisplayModeId = pick?.id ?: 0
                // Ignored while a mode is held, so only where there is none.
                attributes.preferredRefreshRate = if (pick == null) BatteryUse.SAVER_FRAME_RATE else 0f
                Log.d(TAG, "Saver: held to mode ${pick?.let { "${it.id} (${it.refreshRate} Hz)" } ?: "none, 30 Hz asked"} of ${modes.joinToString { "${it.id} ${it.width}x${it.height} ${it.refreshRate} Hz" }}")
            } else if (!low && maximum && display != null) {
                fun android.view.Display.Mode.panel() = PanelMode(modeId, physicalWidth, physicalHeight, refreshRate)
                val peak = peakMode(display.supportedModes.map { it.panel() }, display.mode.panel())
                attributes.preferredDisplayModeId = peak?.id ?: 0
                attributes.preferredRefreshRate = 0f
            } else {
                attributes.preferredDisplayModeId = 0
                attributes.preferredRefreshRate = 0f
            }
            if (previousMode != attributes.preferredDisplayModeId || previousRate != attributes.preferredRefreshRate) {
                window.attributes = attributes
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.decorView.requestedFrameRate = when {
                    low -> View.REQUESTED_FRAME_RATE_CATEGORY_LOW
                    maximum -> View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
                    else -> View.REQUESTED_FRAME_RATE_CATEGORY_DEFAULT
                }
                window.setFrameRateBoostOnTouchEnabled(true)
            }
        }.onFailure { Log.w(TAG, "Could not set the frame rate", it) }
    }
}
