package com.dd3boh.outertune.viewmodels

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import dagger.hilt.android.qualifiers.ApplicationContext
import com.dd3boh.outertune.utils.dataStore
import com.dd3boh.outertune.constants.ContentLanguageKey
import com.dd3boh.outertune.constants.ContentCountryKey
import android.content.Context
import com.dd3boh.outertune.models.ContentFilter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd3boh.outertune.db.MusicDatabase
import com.dd3boh.outertune.db.entities.SearchHistory
import com.zionhuang.innertube.YouTube
import com.zionhuang.innertube.models.YTItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import com.zionhuang.innertube.models.SongItem
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class OnlineSearchSuggestionViewModel @Inject constructor(
    @ApplicationContext context: Context,
    database: MusicDatabase,
) : ViewModel() {
    val query = MutableStateFlow("")
    private val retries = MutableStateFlow(0)
    fun retry() { retries.value++ }
    private val _viewState = MutableStateFlow(SearchSuggestionViewState())
    val viewState = _viewState.asStateFlow()

    init {
        // The language and the country YouTube answers in: a change asks again for what is typed,
        // so the suggestions on screen are never left in the old language.
        val contentLocale = context.dataStore.data
            .map { it[ContentLanguageKey].orEmpty() to it[ContentCountryKey].orEmpty() }
            .distinctUntilChanged()
        // Cache only within this search session. Reapply filters even for repeated queries.
        val recent = android.util.LruCache<String, List<SongItem>>(10)
        viewModelScope.launch {
            combine(query, contentLocale, retries) { query, locale, attempt ->
                Triple(query, locale, attempt)
            }.flatMapLatest { (query, locale, attempt) ->
                if (query.isEmpty()) {
                    recent.evictAll()
                    database.searchHistory().map { history ->
                        SearchSuggestionViewState(
                            history = history
                        )
                    }
                } else {
                    flow {
                        emit(SearchSuggestionViewState(input = query, loading = true))
                        val key = "$locale/$attempt/$query"
                        recent.get(key)?.let {
                            emit(SearchSuggestionViewState(input = query, items = ContentFilter.current.apply(it)))
                            return@flow
                        }
                        delay(if (query.length == 1) 180L else 110L)
                        val result = YouTube.search(query, YouTube.SearchFilter.FILTER_SONG)
                        val songs = result.getOrNull()?.items.orEmpty().filterIsInstance<SongItem>().distinctBy { it.id }
                        if (songs.isNotEmpty()) recent.put(key, songs)
                        emit(SearchSuggestionViewState(input = query, failed = result.isFailure,
                            items = ContentFilter.current.apply(songs)))
                    }
                }
            }.collect {
                _viewState.value = it
            }
        }
    }
}

data class SearchSuggestionViewState(
    val history: List<SearchHistory> = emptyList(),
    val input: String = "",
    val loading: Boolean = false,
    val failed: Boolean = false,
    val items: List<YTItem> = emptyList(),
)
