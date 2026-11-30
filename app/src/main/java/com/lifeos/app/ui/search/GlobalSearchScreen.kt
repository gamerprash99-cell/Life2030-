package com.lifeos.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifeos.app.core.di.LambdaViewModelFactory
import com.lifeos.app.core.di.LocalServiceLocator
import com.lifeos.app.data.db.entities.CaptureEntity
import com.lifeos.app.data.db.entities.DiaryEntity
import com.lifeos.app.data.repository.CaptureRepository
import com.lifeos.app.data.repository.DiaryRepository
import com.lifeos.app.ui.components.LifeOSEmptyState
import com.lifeos.app.ui.components.LifeOSIconBadge
import com.lifeos.app.ui.components.LifeOSIconButton
import com.lifeos.app.ui.components.LifeOSPill
import com.lifeos.app.ui.components.LifeOSSearchBar
import com.lifeos.app.ui.components.LifeOSSkeletonList
import com.lifeos.app.ui.components.LifeOSSurface
import com.lifeos.app.ui.theme.LifeOSMonoFamily
import com.lifeos.app.ui.theme.LifeOSSpacing
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SearchUiState(
    val query: String = "",
    val loading: Boolean = false,
    val searched: Boolean = false,
    val diary: List<DiaryEntity> = emptyList(),
    val captures: List<CaptureEntity> = emptyList()
) {
    val total: Int get() = diary.size + captures.size
}

/**
 * Searches the durable text modules — Diary and Captures — in one pass. Local
 * SQLite LIKE: instant, offline, and no index to keep in sync. Notes is not in
 * this list because the module is retired from the product; the task, habit and
 * expense modules are reachable from their own tabs and from the timeline.
 */
class GlobalSearchViewModel(
    private val diaryRepository: DiaryRepository,
    private val captureRepository: CaptureRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private val queryFlow = MutableStateFlow("")

    init {
        viewModelScope.launch {
            // collectLatest cancels an in-flight search when the query changes,
            // so results always belong to the newest keystroke.
            queryFlow.collectLatest { q -> runSearch(q) }
        }
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        queryFlow.value = value
    }

    private suspend fun runSearch(raw: String) {
        val q = raw.trim()
        if (q.isEmpty()) {
            _state.update { it.copy(loading = false, searched = false, diary = emptyList(), captures = emptyList()) }
            return
        }
        _state.update { it.copy(loading = true, searched = true) }
        val diary = runCatching { diaryRepository.search(q) }.getOrDefault(emptyList())
        val captures = runCatching { captureRepository.search(q) }.getOrDefault(emptyList())
        _state.update { it.copy(loading = false, diary = diary, captures = captures) }
    }
}

/**
 * One field across the whole app. Results are grouped by module with honest
 * counts, and each row opens its source. Nothing is fuzzy or invented — it is
 * a straight text match over stored rows.
 */
@Composable
fun GlobalSearchScreen(
    onBack: () -> Unit,
    onOpenDiary: (String) -> Unit,
    onOpenCapture: (String) -> Unit
) {
    val locator = LocalServiceLocator.current
    val viewModel: GlobalSearchViewModel = viewModel(
        factory = LambdaViewModelFactory {
            GlobalSearchViewModel(locator.diaryRepository, locator.captureRepository)
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = LifeOSSpacing.screenPadding,
            end = LifeOSSpacing.screenPadding,
            top = LifeOSSpacing.md,
            bottom = LifeOSSpacing.sectionSpacing
        ),
        verticalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.sm)
            ) {
                LifeOSIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("search_back_button")
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        "Search",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.searched && !state.loading) {
                        Text(
                            "${state.total} result${if (state.total == 1) "" else "s"} across your archive",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.searched && !state.loading && state.total > 0) {
                    LifeOSPill(
                        text = "${state.total}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        item {
            LifeOSSearchBar(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = "Search diary entries & memories…",
                leadingIcon = Icons.Filled.Search,
                modifier = Modifier.testTag("global_search_input")
            )
        }

        when {
            state.query.isBlank() -> item {
                LifeOSEmptyState(
                    icon = Icons.Filled.Search,
                    title = "Search your archive",
                    body = "Instant offline search across your diary entries, photos, videos, and voice notes."
                )
            }
            state.loading -> item { LifeOSSkeletonList(rows = 4) }
            state.total == 0 -> item {
                LifeOSEmptyState(
                    icon = Icons.Filled.Search,
                    title = "No matches found",
                    body = "Nothing stored locally matches “${state.query}”."
                )
            }
            else -> {
                if (state.diary.isNotEmpty()) {
                    item {
                        SearchGroupHeader(
                            title = "Diary",
                            count = state.diary.size,
                            accent = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(state.diary, key = { "d" + it.id }) { entry ->
                        ResultRow(
                            icon = Icons.Filled.Book,
                            accent = MaterialTheme.colorScheme.primary,
                            title = entry.title?.takeIf { it.isNotBlank() } ?: "Journal Entry",
                            subtitle = entry.content.trim().take(140),
                            leading = formatDate(entry.dateEpochDay),
                            onClick = { onOpenDiary(entry.id) }
                        )
                    }
                }
                if (state.captures.isNotEmpty()) {
                    item {
                        SearchGroupHeader(
                            title = "Memories",
                            count = state.captures.size,
                            accent = MaterialTheme.colorScheme.secondary
                        )
                    }
                    items(state.captures, key = { "c" + it.id }) { capture ->
                        ResultRow(
                            icon = Icons.Filled.PhotoCamera,
                            accent = MaterialTheme.colorScheme.secondary,
                            title = capture.text?.takeIf { it.isNotBlank() } ?: capture.type.lowercase().replaceFirstChar { it.uppercase() },
                            subtitle = capture.placeLabel ?: capture.moodKey ?: capture.type.lowercase(),
                            onClick = { onOpenCapture(capture.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchGroupHeader(title: String, count: Int, accent: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = LifeOSSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = accent
        )
        Text(
            "· $count",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    leading: String? = null
) {
    LifeOSSurface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(LifeOSSpacing.md)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LifeOSSpacing.md)
        ) {
            LifeOSIconBadge(
                icon = icon,
                contentDescription = null,
                tint = accent,
                size = 42.dp
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            leading?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = LifeOSMonoFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun formatDate(epochDay: Long): String =
    SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(epochDay * 86_400_000L))
