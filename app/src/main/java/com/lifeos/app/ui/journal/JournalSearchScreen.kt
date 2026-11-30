package com.lifeos.app.ui.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.domain.usecase.SearchDiaryEntriesUseCase
import com.lifeos.app.ui.theme.FrauncesFamily
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalSearchUiState(
    val query: String = "",
    val moodKey: String? = null,
    val results: List<JournalEntryCardModel> = emptyList(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false
)

class JournalSearchViewModel(
    private val searchUseCase: SearchDiaryEntriesUseCase,
    private val debounceMillis: Long = 200L
) : ViewModel() {

    private val _state = MutableStateFlow(JournalSearchUiState())
    val state: StateFlow<JournalSearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _state.update { it.copy(query = newQuery) }
        scheduleSearch()
    }

    fun onMoodSelect(moodKey: String?) {
        _state.update { current ->
            current.copy(moodKey = if (current.moodKey == moodKey) null else moodKey)
        }
        scheduleSearch(immediate = true)
    }

    fun clearQuery() {
        searchJob?.cancel()
        _state.update { it.copy(query = "", results = emptyList(), isSearching = false, hasSearched = false) }
    }

    private fun scheduleSearch(immediate: Boolean = false) {
        searchJob?.cancel()
        val current = _state.value
        if (current.query.isBlank()) {
            _state.update { it.copy(results = emptyList(), isSearching = false, hasSearched = false) }
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate && debounceMillis > 0L) delay(debounceMillis)
            _state.update { it.copy(isSearching = true) }
            val rows = searchUseCase(query = _state.value.query, moodKey = _state.value.moodKey)
            _state.update {
                it.copy(
                    results = rows.map { entity -> entity.toJournalCardModel() },
                    isSearching = false,
                    hasSearched = true
                )
            }
        }
    }
}

@Composable
fun JournalSearchScreen(
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: JournalSearchViewModel = viewModel(
        factory = LambdaViewModelFactory {
            JournalSearchViewModel(locator.searchDiaryEntriesUseCase)
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val palette = LocalJournalPalette.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.inkPrimary)
            }
            Text(
                text = "Search Archive",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = FrauncesFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.inkPrimary
            )
        }

        // Search Bar
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text("Search titles, words, or #tags…", color = palette.inkMuted) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = palette.inkMuted) },
            trailingIcon = {
                if (state.query.isNotEmpty()) {
                    IconButton(onClick = viewModel::clearQuery) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = palette.inkMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = palette.paperLeaf,
                unfocusedContainerColor = palette.paperLeaf,
                focusedBorderColor = palette.forestInk,
                unfocusedBorderColor = palette.hairline,
                focusedTextColor = palette.inkPrimary,
                unfocusedTextColor = palette.inkPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("journal_search_input")
        )

        JournalMoodStrip(
            selectedMoodKey = state.moodKey,
            onSelectMood = viewModel::onMoodSelect,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        // Results Body
        when {
            state.isSearching -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.forestInk)
                }
            }
            !state.hasSearched -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.paperLeaf,
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Search, null, tint = palette.terracotta, modifier = Modifier.size(32.dp))
                            Text(
                                text = "Search across every page",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFamily),
                                color = palette.inkPrimary
                            )
                            Text(
                                text = "Type any keyword, memory, or tag above — all searches run privately on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary
                            )
                        }
                    }
                }
            }
            state.results.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No journal pages matched \"${state.query.trim()}\".",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.inkSecondary
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "match_count") {
                        Text(
                            text = "${state.results.size} matching ${if (state.results.size == 1) "page" else "pages"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                            color = palette.inkMuted
                        )
                    }
                    items(state.results, key = { it.id }) { entry ->
                        JournalEntryCard(
                            entry = entry,
                            onOpen = { onOpenEntry(entry.id) }
                        )
                    }
                }
            }
        }
    }
}
