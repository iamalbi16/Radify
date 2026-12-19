// SPDX-License-Identifier: GPL-3.0
package com.dd3boh.outertune.ui.screens

/** A card keeps its source index for feedback, menu actions and play attribution. */
internal data class HomeCard(val id: String, val slot: Int, val unheard: Boolean)

/** Preserve each source's order. Reserve one place per full column for discovery, when available. */
internal fun homeCards(primary: List<String>, discovery: List<String>): List<HomeCard> {
    val used = HashSet<String>()
    val first = primary.mapIndexedNotNull { i, id -> if (used.add(id)) HomeCard(id, i, false) else null }
    val second = discovery.mapIndexedNotNull { i, id -> if (used.add(id)) HomeCard(id, i, true) else null }
    if (second.isEmpty()) return first
    return buildList {
        var next = 0
        for (card in first) {
            add(card)
            if (size % 4 == 3 && next < second.size) add(second[next++])
        }
        while (next < second.size) add(second[next++])
    }
}
