package com.example.frapperappmob.canvas.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frapperappmob.R
import com.example.frapperappmob.canvas.domain.Badge
import com.example.frapperappmob.canvas.domain.BatchStatus
import com.example.frapperappmob.canvas.domain.Canvas
import com.example.frapperappmob.canvas.domain.CanvasReducer
import com.example.frapperappmob.core.network.ApiError
import com.example.frapperappmob.core.ui.ControlShape
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.Phrase
import com.example.frapperappmob.phrases.domain.PhraseQuery
import com.example.frapperappmob.phrases.domain.QueryMode
import java.time.LocalDate

@Composable
fun MainScreen(
    onOpenSettings: () -> Unit,
    onCreate: (Lang) -> Unit,
    onEdit: (Phrase) -> Unit,
    viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val actions = remember(viewModel) {
        MainActions(
            onLangChange = viewModel::onLangChange,
            onModeChange = viewModel::onModeChange,
            onQueryChange = viewModel::onQueryChange,
            onRun = viewModel::onRun,
            onRetry = viewModel::onRetry,
            onToggleCollapse = viewModel::onToggleCollapse,
            onTagClick = viewModel::onTagClick,
            onDateClick = viewModel::onDateClick,
            onCreate = { onCreate(viewModel.state.value.lang) },
            onEdit = onEdit,
            onDeleteRequest = viewModel::onDeleteRequest,
            onDeleteDismiss = viewModel::onDeleteDismiss,
            onDeleteConfirm = viewModel::onDeleteConfirm,
            onShiftDate = viewModel::onShiftDate,
            onDatePick = viewModel::onDatePick,
            onBadgeClick = viewModel::onBadgeClick,
            onCanvasChange = viewModel::onCanvasChange,
            onClearCanvas = viewModel::onClearCanvas,
            onCollapseAll = viewModel::onCollapseAll,
            onExpandAll = viewModel::onExpandAll,
            onShuffle = viewModel::onShuffle,
            onDedupe = viewModel::onDedupe,
            onResetAll = viewModel::onResetAll,
            onWordLongPress = { word -> openYouglish(context, word) },
        )
    }
    MainContent(state, onOpenSettings, actions)
}

/** Events from the main screen to [MainViewModel]. */
class MainActions(
    val onLangChange: (Lang) -> Unit = {},
    val onModeChange: (QueryMode) -> Unit = {},
    val onQueryChange: (String) -> Unit = {},
    val onRun: () -> Unit = {},
    val onRetry: (Long) -> Unit = {},
    val onToggleCollapse: (Int) -> Unit = {},
    val onTagClick: (Phrase) -> Unit = {},
    val onDateClick: (Phrase) -> Unit = {},
    val onCreate: () -> Unit = {},
    val onEdit: (Phrase) -> Unit = {},
    val onDeleteRequest: (Phrase) -> Unit = {},
    val onDeleteDismiss: () -> Unit = {},
    val onDeleteConfirm: () -> Unit = {},
    val onShiftDate: (Long) -> Unit = {},
    val onDatePick: (LocalDate) -> Unit = {},
    val onBadgeClick: (Badge) -> Unit = {},
    val onCanvasChange: (Int) -> Unit = {},
    val onClearCanvas: () -> Unit = {},
    val onCollapseAll: () -> Unit = {},
    val onExpandAll: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onDedupe: () -> Unit = {},
    val onResetAll: () -> Unit = {},
    val onWordLongPress: (String) -> Unit = {},
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainContent(
    state: MainUiState,
    onOpenSettings: () -> Unit,
    actions: MainActions,
) {
    val colors = FrapperTheme.colors
    var menuOpen by remember { mutableStateOf(false) }
    var tagsOpen by rememberSaveable { mutableStateOf(false) }
    val pagerState = rememberPagerState(initialPage = state.active) { CANVAS_COUNT }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { actions.onCanvasChange(it) }
    }
    // Reset all moves back to the first canvas.
    LaunchedEffect(state.active) {
        if (pagerState.settledPage != state.active) pagerState.scrollToPage(state.active)
    }
    // Scrolling the cards hides the query panel; the arrow in the canvas toolbar brings it back, and so does
    // a card's date or highlighted word, which fill the query (person's decision 2026-12-20).
    var compact by rememberSaveable { mutableStateOf(false) }
    val collapse = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -COLLAPSE_SLOP) compact = true
                return Offset.Zero
            }
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                // FRAPPER opens the menu (a small chevron hints it is tappable), the canvas dots sit in the
                // middle of the bar, the PL/EN toggle in the right corner (person's call, 2026-12-20).
                title = {
                    // The title slot starts 16dp in; the same 16dp at the end keeps the dots on the bar's center.
                    Box(Modifier.fillMaxWidth().padding(end = 16.dp)) {
                        Box(Modifier.align(Alignment.CenterStart).offset(x = (-4).dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(ControlShape)
                                    .clickable(
                                        onClickLabel = stringResource(R.string.menu_more),
                                        role = Role.Button,
                                    ) { menuOpen = true }
                                    .padding(start = 4.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            ) {
                                Text(
                                    stringResource(R.string.app_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 2.4.sp,
                                )
                                Icon(
                                    painterResource(R.drawable.ic_expand_more),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_reset)) },
                                    onClick = {
                                        menuOpen = false
                                        actions.onResetAll()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.menu_settings)) },
                                    onClick = {
                                        menuOpen = false
                                        onOpenSettings()
                                    },
                                )
                            }
                        }
                        Box(Modifier.align(Alignment.Center)) { CanvasDots(state.active, CANVAS_COUNT, colors.onTopBar) }
                        Box(Modifier.align(Alignment.CenterEnd)) {
                            LangToggle(state.lang, actions.onLangChange, colors.onTopBar)
                        }
                    }
                },
                expandedHeight = 48.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.topBar,
                    titleContentColor = colors.onTopBar,
                    actionIconContentColor = colors.onTopBar,
                ),
            )
        },
        floatingActionButton = {
            SmallFloatingActionButton(onClick = actions.onCreate) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add_phrase))
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .nestedScroll(collapse),
        ) {
            AnimatedVisibility(visible = !compact) {
                QueryBar(
                    modes = state.modes,
                    mode = state.mode,
                    query = state.query,
                    canRun = state.canRun,
                    onModeChange = actions.onModeChange,
                    onQueryChange = actions.onQueryChange,
                    onRun = actions.onRun,
                    dateCount = state.dateCount,
                    canGoNextDay = state.canGoNextDay,
                    onShiftDate = actions.onShiftDate,
                    onDatePick = actions.onDatePick,
                )
            }
            if (state.authRejected) AuthBanner(onOpenSettings)
            val badges = state.badges
            CanvasToolbar(
                queryShown = !compact,
                onToggleQuery = { compact = !compact },
                cardCount = state.canvas.cardCount,
                badgeCount = badges.size,
                onClear = actions.onClearCanvas,
                onCollapseAll = actions.onCollapseAll,
                onExpandAll = actions.onExpandAll,
                onShuffle = actions.onShuffle,
                onDedupe = actions.onDedupe,
                onTags = { tagsOpen = true },
            )
            HorizontalPager(state = pagerState, beyondViewportPageCount = 1, modifier = Modifier.fillMaxSize()) { page ->
                val canvas = state.canvases[page]
                if (canvas.batches.isEmpty()) {
                    EmptyCanvas()
                } else {
                    CanvasList(canvas, state.canQuery, actions, onQueryFilled = { compact = false })
                }
            }
            if (tagsOpen) {
                TagsSheet(
                    badges = badges,
                    onBadgeClick = {
                        tagsOpen = false
                        actions.onBadgeClick(it)
                    },
                    onDismiss = { tagsOpen = false },
                )
            }
            state.deleting?.let { DeleteDialog(it, state.authRejected, actions) }
        }
    }
}

/**
 * The list item to show first after batches from [seenBatchId] on were added. A query result goes to the top.
 * A phrase made in the editor keeps the place in the feed, unless the feed was at the top already.
 */
internal fun scrollTarget(canvas: Canvas, seenBatchId: Long, firstItem: Int): Int {
    val added = canvas.batches.filter { it.id >= seenBatchId }
    if (firstItem == 0 || added.isEmpty() || added.any { !it.created }) return 0
    // Each created batch is two items: its label and its card.
    return firstItem + added.size * 2
}

@Composable
private fun CanvasList(canvas: Canvas, canQuery: Boolean, actions: MainActions, onQueryFilled: () -> Unit) {
    val listState = rememberLazyListState()
    // The card last touched (its running number): it keeps its outline until another card is touched.
    var activeSeq by rememberSaveable { mutableStateOf<Int?>(null) }
    // The list leaves the screen while the editor or Settings is open, so what it has already shown is saved:
    // coming back must not look like a new batch and jump to the top.
    var seenBatchId by rememberSaveable { mutableLongStateOf(canvas.nextBatchId) }
    // Read while composing: once the new batch is laid out, the list has already moved on to other indexes.
    val (firstItem, firstOffset) = remember(canvas.nextBatchId) {
        Snapshot.withoutReadObservation { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
    }
    LaunchedEffect(canvas.nextBatchId) {
        if (canvas.nextBatchId == seenBatchId) return@LaunchedEffect
        val target = scrollTarget(canvas, seenBatchId, firstItem)
        seenBatchId = canvas.nextBatchId
        listState.scrollToItem(target, if (target == 0) 0 else firstOffset)
    }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 72.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        canvas.batches.forEach { batch ->
            item(key = "batch-${batch.id}") {
                BatchHeader(batch, retryEnabled = canQuery, onRetry = { actions.onRetry(batch.id) })
            }
            val status = batch.status
            if (status is BatchStatus.Results) {
                items(status.cards, key = { "card-${it.seq}" }) { card ->
                    PhraseCard(
                        card = card,
                        onToggleCollapse = { actions.onToggleCollapse(card.seq) },
                        onTagClick = {
                            actions.onTagClick(card.phrase)
                            onQueryFilled()
                        },
                        onDateClick = {
                            actions.onDateClick(card.phrase)
                            onQueryFilled()
                        },
                        onEdit = { actions.onEdit(card.phrase) },
                        onDelete = { actions.onDeleteRequest(card.phrase) },
                        onWordLongPress = actions.onWordLongPress,
                        active = card.seq == activeSeq,
                        onActivate = { activeSeq = card.seq },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCanvas() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
    ) {
        Text(
            stringResource(R.string.canvas_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            stringResource(R.string.canvas_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun AuthBanner(onOpenSettings: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = scheme.errorContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Icon(painterResource(R.drawable.ic_error), contentDescription = null, tint = scheme.error, modifier = Modifier.size(20.dp))
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            ) {
                Text(stringResource(R.string.auth_banner_title), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                Text(stringResource(R.string.auth_banner_text), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            }
            TextButton(onClick = onOpenSettings) { Text(stringResource(R.string.auth_banner_action)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LangToggle(lang: Lang, onLangChange: (Lang) -> Unit, contentColor: Color) {
    SingleChoiceSegmentedButtonRow {
        Lang.entries.forEachIndexed { index, item ->
            SegmentedButton(
                selected = item == lang,
                onClick = { onLangChange(item) },
                shape = SegmentedButtonDefaults.itemShape(index, Lang.entries.size, baseShape = ControlShape),
                icon = {},
                contentPadding = PaddingValues(0.dp),
                // Low and wide: flat in the top bar, an easy target for a thumb (person's call, 2026-12-20).
                modifier = Modifier.size(width = 56.dp, height = 24.dp),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = contentColor,
                    activeContentColor = FrapperTheme.colors.topBar,
                    activeBorderColor = contentColor,
                    inactiveContainerColor = Color.Transparent,
                    inactiveContentColor = contentColor,
                    inactiveBorderColor = contentColor,
                ),
            ) {
                Text(stringResource(if (item == Lang.PL) R.string.lang_pl else R.string.lang_en))
            }
        }
    }
}

private val previewCanvas = run {
    val phrase = Phrase(
        1842, Lang.PL, "Zależy mi na tym projekcie.", "I care about this project.",
        "Zależy mi na", "11100", "11100", "2026-03-14",
    )
    var c = CanvasReducer.prepend(Canvas(), Lang.PL, QueryMode.SLICE, "12o", null)
    c = CanvasReducer.prepend(c, Lang.PL, QueryMode.TAIL, "tail 200, count 10", PhraseQuery.Tail(200, 10))
    c = CanvasReducer.complete(c, c.batches.first().id, listOf(phrase, phrase.copy(id = 1841)))
    CanvasReducer.prepend(c, Lang.PL, QueryMode.COUNT, "default", PhraseQuery.Count(null))
}

private val previewCanvases = listOf(previewCanvas, Canvas(), Canvas(), Canvas())

@Composable
private fun PreviewMain(state: MainUiState) = FrapperTheme(state.lang) {
    MainContent(state, {}, MainActions())
}

@Preview
@Composable
private fun MainEmptyPreview() = PreviewMain(MainUiState(Lang.EN))

@Preview
@Composable
private fun MainResultsPreview() = PreviewMain(
    MainUiState(Lang.PL, mode = QueryMode.TAIL, query = "200:10", canvases = previewCanvases, running = true),
)

@Preview
@Composable
private fun MainAuthPreview() = PreviewMain(MainUiState(Lang.PL, canvases = previewCanvases, authRejected = true))

@Composable
private fun DeleteDialog(del: DeleteState, authRejected: Boolean, actions: MainActions) {
    val phrase = del.phrase
    AlertDialog(
        onDismissRequest = actions.onDeleteDismiss,
        title = { Text(stringResource(R.string.delete_title, phrase.id)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(phrase.target, style = MaterialTheme.typography.bodyLarge)
                Text(phrase.translate, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.delete_text), style = MaterialTheme.typography.bodyMedium)
                when (val e = del.error) {
                    null -> null
                    is ApiError.Http -> stringResource(R.string.delete_error_http, e.code)
                    is ApiError.Validation -> e.message
                    else -> stringResource(R.string.delete_error_network)
                }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = actions.onDeleteConfirm,
                enabled = !del.busy && !authRejected,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = actions.onDeleteDismiss, enabled = !del.busy) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private const val COLLAPSE_SLOP = 6f

/** YouGlish pronunciations of an English word in a Custom Tab. */
private fun openYouglish(context: Context, word: String) {
    val url = "https://youglish.com/pronounce/${Uri.encode(word)}/english".toUri()
    try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, url)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.youglish_no_browser, Toast.LENGTH_SHORT).show()
    }
}

/** Which of the canvases is showing: one dot each, the active one solid. */
@Composable
private fun CanvasDots(active: Int, count: Int, color: Color) {
    val position = stringResource(R.string.canvas_position, active + 1, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.semantics { contentDescription = position },
    ) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (i == active) color else color.copy(alpha = 0.35f)),
            )
        }
    }
}

