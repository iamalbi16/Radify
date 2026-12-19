/*
 * Copyright (C) 2024 z-huang/InnerTune
 * Copyright (C) 2025 O﻿ute﻿rTu﻿ne Project
 *
 * SPDX-License-Identifier: GPL-3.0
 *
 * For any other attributions, refer to the git commit history
 */

package com.dd3boh.outertune.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import com.dd3boh.outertune.ui.dialog.TogetherSheet
import com.dd3boh.outertune.ui.screens.walkthrough.TourInSheet
import com.dd3boh.outertune.ui.utils.OpensOnScreen
import com.dd3boh.outertune.ui.component.FloatingTopBar

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import com.dd3boh.outertune.LocalPlayerAwareWindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SdCard
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Battery5Bar
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import com.dd3boh.outertune.ui.component.ScreenBackHandler
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dd3boh.outertune.LocalUpdateChecker
import com.dd3boh.outertune.R
import com.dd3boh.outertune.constants.TopBarInsets
import com.dd3boh.outertune.ui.component.ColumnWithContentPadding
import com.dd3boh.outertune.ui.screens.walkthrough.Tour
import com.dd3boh.outertune.ui.screens.walkthrough.tourTarget
import com.dd3boh.outertune.constants.Unreleased
import com.dd3boh.outertune.ui.component.PreferenceEntry
import com.dd3boh.outertune.ui.dialog.togetherAvailable
import com.dd3boh.outertune.ui.component.button.IconButton
import com.dd3boh.outertune.ui.component.button.backButtonSurface
import com.dd3boh.outertune.ui.utils.backToMain
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.Dp
import com.dd3boh.outertune.ui.utils.LocalLandscape
import com.dd3boh.outertune.ui.screens.recap.RecapBanner
import com.dd3boh.outertune.ui.screens.recap.rememberRecapInSettings

val SETTINGS_TAG = "Settings"

/**
 * The way in to everything else.
 *
 * Eleven entries in four cards, and every one carries a line saying what is behind it, because a
 * list of bare nouns makes you open three screens to find one switch. The cards group by what you
 * came here to change: your music, how the app presents it, what it keeps on the device, and the
 * app itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    tourRunning: Boolean = false,
) {
    // What is typed in the search over the list. Kept through a visit to a result's screen, and
    // through a turn of the phone, which can change the list into the two panes and back. The
    // tour points at the list's own groups, so it empties the search when it starts.
    var query by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(tourRunning) { if (tourRunning) query = "" }
    if (Unreleased.SETTINGS_SEARCH) ScreenBackHandler(enabled = query.isNotEmpty()) { query = "" }

    // What the panes hold once chosen there, so that turning the phone upright opens that screen
    // as a page of its own, as Samsung's settings do; and what a page that was open upright is to
    // open in the panes as the phone turns (SettingsFollowTheTurn).
    var picked by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    val listHandle = remember(navController) { runCatching { navController.getBackStackEntry(Tour.ROUTE_SETTINGS).savedStateHandle }.getOrNull() }
    val pending by remember(listHandle) { listHandle?.getStateFlow<ArrayList<String>?>(SETTINGS_PANES_OPEN, null) ?: MutableStateFlow<ArrayList<String>?>(null) }.collectAsState()

    // A window wide enough for it has the list and the chosen screen side by side.
    if (Unreleased.SETTINGS_TWO_PANE && LocalLandscape.current.windowWidth >= SettingsTwoPaneMinWidth) {
        SettingsTwoPane(
            navController, scrollBehavior, tourRunning, query, onQueryChange = { query = it },
            initialOpen = pending,
            onOpen = {
                picked = ArrayList(it)
                if (pending != null) listHandle?.set(SETTINGS_PANES_OPEN, null)
            },
        )
        return
    }
    // Upright again after the panes: the screen chosen there opens as a page of its own.
    LaunchedEffect(Unit) {
        picked?.let { chain ->
            picked = null
            if (!tourRunning) chain.forEach { navController.navigate(it) }
        }
    }
    val focus = LocalFocusManager.current

    val recapYear = rememberRecapInSettings()
    val categories = settingsGroups().flatten().associateBy { it.route }
    @Composable
    fun group(modifier: Modifier, vararg rows: Pair<String, Modifier>) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            rows.forEachIndexed { i, (route, target) ->
                val category = categories[route] ?: return@forEachIndexed
                val top = if (i == 0) 18.dp else 5.dp
                val bottom = if (i == rows.lastIndex) 18.dp else 5.dp
                Surface(
                    modifier = target.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(top, top, bottom, bottom),
                ) {
                    Row(
                        Modifier.clickable { navController.navigate(route) }
                            .heightIn(min = 48.dp).padding(horizontal = 15.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        Icon(category.icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(category.title), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Icon(Icons.Rounded.ChevronRight, null, Modifier.size(16.dp))
                    }
                }
            }
        }
    }
    val you: @Composable () -> Unit = {
        group(Modifier.tourTarget(Tour.SETTINGS_YOU),
            "settings/account_sync" to Modifier.tourTarget(Tour.ROW_ACCOUNT),
            "settings/appearance" to Modifier.tourTarget(Tour.ROW_LOOK_AND_FEEL))
    }
    val lookAndSound: @Composable () -> Unit = {
        group(Modifier.tourTarget(Tour.SETTINGS_LOOK_AND_SOUND),
            "settings/player" to Modifier.tourTarget(Tour.ROW_PLAYER),
            "settings/library" to Modifier.tourTarget(Tour.ROW_LIBRARY),
            "settings/library/lyrics" to Modifier)
    }
    val kept: @Composable () -> Unit = {
        group(Modifier.tourTarget(Tour.SETTINGS_KEPT),
            "settings/storage" to Modifier.tourTarget(Tour.ROW_STORAGE),
            "settings/privacy" to Modifier.tourTarget(Tour.ROW_PRIVACY),
            "settings/battery" to Modifier.tourTarget(Tour.ROW_BATTERY),
            "settings/backup" to Modifier.tourTarget(Tour.ROW_BACKUP))
    }
    val rest: @Composable () -> Unit = {
        group(Modifier.tourTarget(Tour.SETTINGS_REST),
            "settings/advanced" to Modifier,
            "settings/updates" to Modifier,
            "settings/about" to Modifier.tourTarget(Tour.ROW_ABOUT))
    }

    // On its side the window shows three rows of a list of eleven, so the cards go two by two:
    // the two about the music on one side, the two about the app on the other.
    val twoByTwo = LocalLandscape.current.active
    ColumnWithContentPadding(
        modifier = Modifier.fillMaxHeight(),
        columnModifier = Modifier
            .padding(horizontal = 16.dp),
        // Room for the keyboard under the results, so that the last of them can be scrolled
        // above it while typing: the window does not shrink for it, edge to edge.
        contentPadding = LocalPlayerAwareWindowInsets.current.union(WindowInsets.ime),
        maxContentWidth = if (twoByTwo) Dp.Unspecified else 720.dp,
    ) {
        if (Unreleased.SETTINGS_SEARCH) {
            SettingsSearchField(query, onQueryChange = { query = it }, modifier = Modifier.tourTarget(Tour.SETTINGS_SEARCH_FIELD))
            Spacer(modifier = Modifier.height(16.dp))
        }
        val searching = Unreleased.SETTINGS_SEARCH && query.isNotBlank()
        // The year's InterTune Recap, from its reveal day: the way back to it after its pop-up, just
        // under the search field. While something is typed the results take its place.
        if (Unreleased.RECAP && recapYear != null && !searching) {
            RecapBanner(recapYear)
            Spacer(modifier = Modifier.height(16.dp))
        }
        if (searching) {
            val search = rememberSettingsSearch()
            val hits = remember(search, query) { search.search(query) }
            SettingsSearchResults(hits, query, onPick = { hit ->
                focus.clearFocus()
                openHit(hit) { route -> navController.navigate(route) }
            })
        } else if (twoByTwo) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    you()
                    Spacer(modifier = Modifier.height(16.dp))
                    kept()
                }
                Column(Modifier.weight(1f)) {
                    lookAndSound()
                    Spacer(modifier = Modifier.height(16.dp))
                    rest()
                }
            }
        } else {
            you()
            Spacer(modifier = Modifier.height(2.dp))

            lookAndSound()
            Spacer(modifier = Modifier.height(16.dp))

            kept()
            Spacer(modifier = Modifier.height(16.dp))

            rest()
        }
    }

    FloatingTopBar(title = stringResource(R.string.settings), navController = navController)
}

/** Keep all the former Home destinations reachable without a current track. */
@Composable
internal fun ListeningDestinations(navController: NavController, history: Modifier, rooms: Modifier) {
    ListeningHistoryLinks(navController, history)
    AccountDestination(navController)
    RoomDestination(navController, rooms)
}

@Composable
internal fun ListeningHistoryLinks(navController: NavController, history: Modifier) {
    PreferenceEntry(
        modifier = history,
        title = { Text(stringResource(R.string.history)) },
        icon = { Icon(Icons.Rounded.History, null) },
        onClick = { navController.navigate("history") },
    )
    PreferenceEntry(
        title = { Text(stringResource(R.string.stats)) },
        icon = { Icon(Icons.AutoMirrored.Rounded.TrendingUp, null) },
        onClick = { navController.navigate("stats") },
    )
}

@Composable
internal fun AccountDestination(navController: NavController) {
    PreferenceEntry(
        title = { Text(stringResource(R.string.account)) },
        icon = { Icon(Icons.Rounded.Person, null) },
        onClick = { navController.navigate("account") },
    )
}

@Composable
internal fun RoomDestination(navController: NavController, rooms: Modifier) {
    if (togetherAvailable) {
        var showRoom by rememberSaveable { mutableStateOf(false) }
        val touring = TourInSheet.stop?.route == Tour.ROUTE_TOGETHER_SHEET
        LaunchedEffect(touring) { if (touring) showRoom = true }
        if (showRoom) OpensOnScreen { TogetherSheet(onDismiss = { showRoom = false }) }
        PreferenceEntry(
            modifier = rooms,
            title = { Text(stringResource(R.string.compact_room)) },
            icon = { Icon(Icons.Rounded.Group, null) },
            onClick = { showRoom = true },
        )
    }
}

@Composable
internal fun NestedSettings(navController: NavController, vararg routes: String) {
    val pages = settingsGroups().flatten().associateBy { it.route }
    routes.forEach { route ->
        val page = pages[route] ?: return@forEach
        PreferenceEntry(
            title = { Text(stringResource(page.title)) },
            icon = { Icon(page.icon, null) },
            onClick = { navController.navigate(route) }
        )
    }
}
