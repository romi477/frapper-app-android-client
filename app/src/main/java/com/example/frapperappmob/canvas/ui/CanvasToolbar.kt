package com.example.frapperappmob.canvas.ui

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.frapperappmob.R
import com.example.frapperappmob.canvas.domain.Badge
import com.example.frapperappmob.core.ui.ControlShape
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.phrases.domain.Lang
import kotlinx.coroutines.launch

/** Tools and card count for the active canvas, and the arrow that shows or hides the query panel. */
@Composable
fun CanvasToolbar(
    queryShown: Boolean,
    onToggleQuery: () -> Unit,
    cardCount: Int,
    badgeCount: Int,
    onClear: () -> Unit,
    onCollapseAll: () -> Unit,
    onExpandAll: () -> Unit,
    onShuffle: () -> Unit,
    onDedupe: () -> Unit,
    onTags: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    // A small panel of its own, so the tools stand out from the dark background.
    // Broom on the left, the counters and the panel arrow on the right, the tools centered on the panel
    // (under the Date tab), so the free space to the left and right panel edges is the same.
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            // The query panel above already ends 8dp under the input row; alone, keep 8dp from the top bar.
            .padding(start = 12.dp, end = 12.dp, top = if (queryShown) 0.dp else 8.dp, bottom = 8.dp)
            .background(scheme.onSurface.copy(alpha = 0.07f), ControlShape)
            .padding(horizontal = 4.dp),
    ) {
        Box(Modifier.align(Alignment.CenterStart)) { Tool(R.drawable.ic_broom, R.string.canvas_clear, onClear) }
        // The first glyph (thin chevrons) leaves more blank in its button than the last (the filled tag),
        // so centering the buttons puts the drawn icons ~2dp right of center; pull them back.
        Row(Modifier.offset(x = (-2).dp)) {
            Tool(R.drawable.ic_unfold_less, R.string.canvas_collapse_all, onCollapseAll)
            Tool(R.drawable.ic_unfold_more, R.string.canvas_expand_all, onExpandAll)
            Tool(R.drawable.ic_shuffle, R.string.canvas_shuffle, onShuffle)
            Tool(R.drawable.ic_filter_list, R.string.canvas_dedupe, onDedupe)
            Tool(R.drawable.ic_label, R.string.canvas_tags, onTags)
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterEnd)) {
            // All cards / unique tags, e.g. "15 / 8".
            val counts = pluralStringResource(R.plurals.canvas_counts_description, cardCount, cardCount, badgeCount)
            Text(
                stringResource(R.string.canvas_counts, cardCount, badgeCount),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.semantics { contentDescription = counts },
            )
            Tool(
                if (queryShown) R.drawable.ic_expand_less else R.drawable.ic_expand_more,
                if (queryShown) R.string.query_collapse else R.string.query_expand,
                onToggleQuery,
                // Brand color while the query panel is hidden, so the way back is easy to spot.
                tint = if (queryShown) scheme.onSurfaceVariant else scheme.primary,
            )
        }
    }
}

@Composable
private fun Tool(icon: Int, label: Int, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    // 32dp like the tabs and the input row above, so all three bars share one height.
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 32.dp) {
        IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
            Icon(
                painterResource(icon),
                contentDescription = stringResource(label),
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Unique tags of the canvas; a tap searches the tag, Copy all puts them on the clipboard as `a; b; c`. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TagsSheet(badges: List<Badge>, onBadgeClick: (Badge) -> Unit, onDismiss: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.tags_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (badges.isEmpty()) {
                            stringResource(R.string.tags_empty)
                        } else {
                            pluralStringResource(R.plurals.tags_subtitle, badges.size, badges.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OutlinedButton(
                    enabled = badges.isNotEmpty(),
                    shape = ControlShape,
                    onClick = {
                        val text = badges.joinToString("; ") { it.text }
                        scope.launch {
                            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("tags", text)))
                            copied = true
                        }
                    },
                ) {
                    Icon(painterResource(R.drawable.ic_content_copy), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (copied) R.string.tags_copied else R.string.tags_copy_all))
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                badges.forEach { badge -> BadgeChip(badge) { onBadgeClick(badge) } }
            }
        }
    }
}

@Composable
private fun BadgeChip(badge: Badge, onClick: () -> Unit) {
    // Tag colors follow the card's language, not the current toggle.
    FrapperTheme(lang = badge.lang) {
        Surface(
            onClick = onClick,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(8.dp),
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(badge.text, style = MaterialTheme.typography.labelLarge)
                if (badge.count > 1) {
                    Text(
                        stringResource(R.string.tags_count, badge.count),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CanvasToolbarPreview() = FrapperTheme(Lang.PL) {
    CanvasToolbar(true, {}, 10, 9, {}, {}, {}, {}, {}, {})
}
