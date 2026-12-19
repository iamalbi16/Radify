// SPDX-License-Identifier: GPL-3.0
package com.dd3boh.outertune.ui.component.items

import com.zionhuang.innertube.models.ArtistItem
import com.zionhuang.innertube.models.PlaylistItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class FavoritesCoverTest {
    private val remote = PlaylistItem(
        id = "LM", title = "Liked Music", author = null, songCountText = "Auto playlist",
        thumbnail = null, playEndpoint = null, shuffleEndpoint = null, radioEndpoint = null,
    )

    @Test fun reservedPlaylistUsesTheCoverRegardlessOfServerLanguage() {
        assertTrue(remote.isFavoritesPlaylist)
        assertTrue(remote.copy(id = "VLLM", title = "Titres aimés").isFavoritesPlaylist)
    }

    @Test fun customPlaylistsAndOtherMediaKeepTheirArtwork() {
        assertFalse(remote.copy(id = "PLmine", isEditable = true).isFavoritesPlaylist)
        assertFalse(remote.copy(id = "PLother", title = "Favorites").isFavoritesPlaylist)
        assertFalse(ArtistItem("LM", "Favorites", null, shuffleEndpoint = null, radioEndpoint = null).isFavoritesPlaylist)
    }

    @Test fun compactSearchAndPlaylistLabels() {
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/values/strings.xml")).getElementsByTagName("string")
        val labels = (0 until xml.length).map { xml.item(it) }.associate {
            it.attributes.getNamedItem("name").nodeValue to it.textContent
        }
        assertEquals("Discover your next favorite?", labels["search_yt_music"])
        assertEquals("Search online", labels["search_online"])
        assertEquals("Favorites", labels["liked_songs"])
        assertEquals("Your playlists", labels["your_youtube_playlists"])
    }
}
