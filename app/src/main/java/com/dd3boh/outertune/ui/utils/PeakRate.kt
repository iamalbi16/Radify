// SPDX-License-Identifier: GPL-3.0
package com.dd3boh.outertune.ui.utils

/** Keep the panel resolution unchanged, including on a secondary display. */
internal data class PanelMode(val id: Int, val width: Int, val height: Int, val hz: Float)

internal fun peakMode(modes: List<PanelMode>, current: PanelMode): PanelMode? {
    val compatible = modes.filter {
        it.width == current.width && it.height == current.height && it.hz.isFinite() && it.hz > 0f
    }
    val peak = compatible.maxByOrNull { it.hz } ?: return null
    // An explicit request is unnecessary for a fixed-rate panel. Never ask for a downgrade.
    if (peak.hz < current.hz || compatible.none { it.hz < peak.hz - 0.5f }) return null
    return if (current.hz == peak.hz) current else peak
}
