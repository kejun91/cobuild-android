package com.example.cobuild

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cobuild.audio.AudioRepo
import com.example.cobuild.audio.CobuildPlayer
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers

@OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class DictViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = DictRepo(app)
    val audio = AudioRepo(app)
    private val player = CobuildPlayer()

    private val _tab = MutableStateFlow(TabId.DICTIONARY)
    val tab: StateFlow<TabId> = _tab

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _selected = MutableStateFlow<DictEntry?>(null)
    val selected: StateFlow<DictEntry?> = _selected

    private val _playing = MutableStateFlow<String?>(null)
    val playing: StateFlow<String?> = _playing

    val tabState: StateFlow<TabState> = combine(repo.state, _tab) { map, t ->
        map[t] ?: TabState.Idle
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TabState.Idle)

    /** Debounced + dispatcher-offloaded search. */
    val results: StateFlow<List<DictEntry>> = combine(repo.state, _tab, _query) { _, t, q ->
        SearchInputs(t, q)
    }.debounce { input -> if (input.query.isEmpty()) 0L else 120L }
        .flatMapLatest { input ->
            flow { emit(repo.search(input.tab, input.query)) }.flowOn(Dispatchers.Default)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private data class SearchInputs(val tab: TabId, val query: String)

    private var loadJob: Job? = null

    init {
        ensureLoaded(_tab.value)
    }

    fun selectTab(t: TabId) {
        if (_tab.value == t) return
        _tab.value = t
        ensureLoaded(t)
    }

    private fun ensureLoaded(t: TabId) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { repo.load(t) }
    }

    fun retry() {
        viewModelScope.launch { repo.load(_tab.value, force = true) }
    }

    fun setQuery(q: String) { _query.value = q }

    fun selectEntry(entry: DictEntry?) { _selected.value = entry }

    /** Jump straight to a specific entry from the side-nav (e.g. Wordbank regions). */
    fun openByHeadword(t: TabId, headword: String) {
        selectTab(t)
        viewModelScope.launch {
            // Ensure the tab is fully loaded before resolving.
            val loaded = repo.load(t)
            if (loaded is TabState.Loaded) {
                repo.resolve(t, headword)?.let { _selected.value = it }
            }
        }
    }

    fun playAudio(headword: String) {
        if (_playing.value == headword) return
        viewModelScope.launch {
            val file = audio.resolveCacheFile(headword)
            if (file == null) {
                // Audio not bundled (unusual word or asset missing); silently skip.
                return@launch
            }
            _playing.value = headword
            player.play(headword, file) { _playing.value = null }
        }
    }

    fun stopAudio() {
        player.stop()
        _playing.value = null
    }

    override fun onCleared() {
        super.onCleared()
        player.stop()
        audio.close()
    }
}
