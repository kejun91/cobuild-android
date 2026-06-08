package com.example.cobuild.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cobuild.DictEntry
import com.example.cobuild.DictViewModel
import com.example.cobuild.TabState
import com.example.cobuild.audio.AudioRepo
import com.example.cobuild.ui.components.AlphabetScrollBar
import com.example.cobuild.ui.components.BrandHeader
import com.example.cobuild.ui.components.CobuildNavDrawerContent
import com.example.cobuild.ui.components.EntryListItem
import com.example.cobuild.ui.components.ModernSearchField
import com.example.cobuild.ui.components.SectionHeader
import com.example.cobuild.ui.components.SkeletonList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: DictViewModel) {
    val tab by vm.tab.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val results by vm.results.collectAsStateWithLifecycle()
    val tabState by vm.tabState.collectAsStateWithLifecycle()
    val audioState by vm.audio.setupState.collectAsStateWithLifecycle()
    val playing by vm.playing.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val audioReady = audioState is AudioRepo.SetupState.Ready

    // Track scroll direction to collapse the search field while reading.
    var searchVisible by remember { mutableStateOf(true) }
    val nestedScroll = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): androidx.compose.ui.geometry.Offset {
                val dy = available.y
                if (dy < -4f) searchVisible = false       // scrolling content down (reading further)
                else if (dy > 4f) searchVisible = true    // scrolling back up
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }
    // Always reveal when switching tabs or clearing query.
    LaunchedEffect(tab, query) { searchVisible = true }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            CobuildNavDrawerContent(
                selected = tab,
                audioReady = audioReady,
                onSelect = {
                    vm.selectTab(it)
                    scope.launch { drawerState.close() }
                },
                onSelectWordbankRegion = { headword ->
                    vm.openByHeadword(com.example.cobuild.TabId.WORDBANK, headword)
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(modifier = Modifier.fillMaxSize()) {
                BrandHeader(
                    tab = tab,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    subtitle = when (val s = tabState) {
                        is TabState.Loaded -> "${s.entries.size} entries"
                        is TabState.Loading -> "Loading…"
                        is TabState.Error -> "Error"
                        else -> "COBUILD"
                    }
                )

                AnimatedVisibility(
                    visible = searchVisible,
                    enter = androidx.compose.animation.expandVertically() + fadeIn(),
                    exit = androidx.compose.animation.shrinkVertically() + fadeOut(),
                ) {
                    ModernSearchField(
                        value = query,
                        onChange = vm::setQuery,
                        placeholder = "Search ${tab.label.lowercase()}…"
                    )
                }

                Box(modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(nestedScroll)) {
                    when (val s = tabState) {
                        TabState.Idle -> SkeletonList()
                        is TabState.Loading -> {
                            Column {
                                LinearProgressIndicator(
                                    progress = { (s.progressPct / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                                SkeletonList()
                            }
                        }
                        is TabState.Error -> ErrorState(s.message, vm::retry)
                        is TabState.Loaded -> ResultsList(
                            entries = results,
                            query = query,
                            playing = playing,
                            audioReady = audioReady,
                            onClick = { vm.selectEntry(it) },
                            onPlayAudio = { vm.playAudio(it.headword) }
                        )
                    }
                }
            }

            // Bottom audio-setup banner
            AnimatedVisibility(
                visible = audioState !is AudioRepo.SetupState.Ready && audioState !is AudioRepo.SetupState.Failed,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .zIndex(2f),
            ) {
                AudioSetupBanner(audioState)
            }
        }

        // Entry detail overlay
        val current = selected
        if (current != null) {
            EntryScreen(
                entry = current,
                playing = playing,
                audioReady = audioReady,
                onClose = { vm.selectEntry(null) },
                onPlay = { vm.playAudio(current.headword) },
            )
        }
    }
}

@Composable
fun ResultsList(
    entries: List<DictEntry>,
    query: String,
    playing: String?,
    audioReady: Boolean,
    onClick: (DictEntry) -> Unit,
    onPlayAudio: (DictEntry) -> Unit,
) {
    if (entries.isEmpty()) {
        EmptyState(query)
        return
    }
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showAlphabetBar = query.isBlank() && entries.size > 30

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 4.dp,
                bottom = 96.dp,
                end = if (showAlphabetBar) 22.dp else 0.dp,
            ),
        ) {
            item("count") {
                SectionHeader(
                    if (query.isBlank()) "Showing ${entries.size} entries (A–Z)"
                    else "${entries.size} ${if (entries.size == 1) "match" else "matches"} for \"$query\""
                )
            }
            items(entries, key = { "${it.record_index}_${it.headword}" }) { entry ->
                EntryListItem(
                    entry = entry,
                    isPlaying = playing == entry.headword,
                    audioReady = audioReady && entry.has_sound,
                    onClick = { onClick(entry) },
                    onPlayAudio = { onPlayAudio(entry) }
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                    modifier = Modifier.padding(start = 20.dp)
                )
            }
        }
        if (showAlphabetBar) {
            AlphabetScrollBar(
                entries = entries,
                headerOffset = 1, // we have one "count" header item
                onJump = { idx ->
                    scope.launch { state.scrollToItem(idx) }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(vertical = 12.dp)
            )
        }
    }
}

@Composable
fun EmptyState(query: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.MenuBook, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (query.isBlank()) "Type to search" else "No matches for \"$query\"",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (query.isBlank()) "Browse 33 000+ entries across all five COBUILD resources."
            else "Try a different spelling or switch tab.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Couldn't load this resource",
            style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        FilledTonalButton(onClick = onRetry) { Text("Try again") }
    }
}

@Composable
fun AudioSetupBanner(state: AudioRepo.SetupState) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Preparing audio library",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold)
                val sub = when (state) {
                    is AudioRepo.SetupState.Copying -> {
                        val pct = (state.progressFraction * 100).toInt()
                        val mb = state.bytesDone / (1024 * 1024)
                        val total = state.bytesTotal / (1024 * 1024)
                        "$pct%  •  ${mb} / ${total} MB"
                    }
                    AudioRepo.SetupState.Checking -> "Locating bundle…"
                    is AudioRepo.SetupState.Ready -> "Ready"
                    is AudioRepo.SetupState.Failed -> "Failed: ${state.message}"
                }
                Text(sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f))
            }
        }
    }
}
