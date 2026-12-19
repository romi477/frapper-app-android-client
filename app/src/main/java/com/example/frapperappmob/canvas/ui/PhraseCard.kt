package com.example.frapperappmob.canvas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.frapperappmob.R
import com.example.frapperappmob.canvas.domain.Card
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.MaskUtils
import com.example.frapperappmob.phrases.domain.Phrase

private val TargetStyle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp)
private val TranslateStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp)
private val MetaStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)

/**
 * The expanded target line. A tap on a highlighted word hands the card's construction tag to
 * [onTagTap]; on EN cards a long press on any word hands that word to [onWordLongPress] (YouGlish).
 * Screen readers get the same as actions.
 */
@Composable
private fun TargetText(phrase: Phrase, onTagTap: () -> Unit, onWordLongPress: (String) -> Unit) {
    val text = highlighted(phrase.target, phrase.targetMask)
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val haptics = LocalHapticFeedback.current
    val youglish = phrase.lang == Lang.EN
    val words = remember(phrase.target, youglish) {
        if (!youglish) {
            emptyList()
        } else {
            MaskUtils.words(phrase.target).mapNotNull { w -> w.trim { !it.isLetterOrDigit() }.ifEmpty { null } }.distinct()
        }
    }
    val marks = remember(phrase.target, phrase.targetMask) { MaskUtils.highlightRanges(phrase.target, phrase.targetMask) }
    val youglishLabel = stringResource(R.string.youglish_action)
    val tagLabel = stringResource(R.string.card_search_tag, phrase.targetTag)
    Text(
        text,
        style = TargetStyle,
        color = MaterialTheme.colorScheme.onSurface,
        onTextLayout = { layout = it },
        modifier = Modifier
            .pointerInput(text, youglish) {
                fun offsetAt(pos: Offset) = layout?.getOffsetForPosition(pos)
                detectTapGestures(
                    onTap = { pos ->
                        val offset = offsetAt(pos) ?: return@detectTapGestures
                        if (marks.any { offset in it }) onTagTap()
                    },
                    onLongPress = if (!youglish) {
                        null
                    } else {
                        { pos ->
                            offsetAt(pos)?.let { MaskUtils.wordAt(text.text, it) }?.let {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onWordLongPress(it)
                            }
                        }
                    },
                )
            }
            .semantics {
                customActions = buildList {
                    if (marks.isNotEmpty()) add(CustomAccessibilityAction(tagLabel) { onTagTap(); true })
                    words.forEach { w -> add(CustomAccessibilityAction("$youglishLabel $w") { onWordLongPress(w); true }) }
                }
            },
    )
}

/**
 * The phrase as words joined by single spaces, with masked words on an amber marker. [muted] draws a
 * quiet gray marker instead, for the translation line, so the target keeps the focus.
 */
@Composable
fun highlighted(text: String, mask: String, muted: Boolean = false): AnnotatedString {
    val colors = FrapperTheme.colors
    val scheme = MaterialTheme.colorScheme
    return remember(text, mask, colors, scheme, muted) {
        val shown = MaskUtils.displayText(text)
        val style = if (muted) {
            SpanStyle(background = scheme.onSurface.copy(alpha = 0.10f), color = scheme.onSurface)
        } else {
            SpanStyle(background = colors.highlight, color = colors.onHighlight)
        }
        buildAnnotatedString {
            append(shown)
            MaskUtils.highlightRanges(text, mask).forEach { addStyle(style, it.first, it.last + 1) }
        }
    }
}

@Composable
fun PhraseCard(
    card: Card,
    onToggleCollapse: () -> Unit,
    onTagClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDateClick: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onWordLongPress: (String) -> Unit = {},
    active: Boolean = false,
    onActivate: () -> Unit = {},
) {
    // Accents follow the card's language, not the current toggle.
    FrapperTheme(lang = card.phrase.lang) {
        PhraseCardContent(
            card, onToggleCollapse, onTagClick, onDateClick, onEdit, onDelete, onWordLongPress, active, onActivate, modifier,
        )
    }
}

@Composable
private fun PhraseCardContent(
    card: Card,
    onToggleCollapse: () -> Unit,
    onTagClick: () -> Unit,
    onDateClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onWordLongPress: (String) -> Unit,
    active: Boolean,
    onActivate: () -> Unit,
    modifier: Modifier,
) {
    val phrase = card.phrase
    val scheme = MaterialTheme.colorScheme
    // Any touch makes the card the active one at once (even if a scroll follows); its thin brand-color
    // outline stays until another card is touched.
    val activate by rememberUpdatedState(onActivate)
    val toggleCollapse by rememberUpdatedState(onToggleCollapse)
    Surface(
        color = scheme.surfaceContainerLowest,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (active) scheme.primary else scheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                // Watches only (Initial pass, nothing consumed), so taps and long-presses inside still work.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    activate()
                }
            }
            // A double tap anywhere on the card (words included) collapses or expands it.
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { toggleCollapse() }) },
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 36.dp)
                    .clickable(onClick = onToggleCollapse)
                    .padding(end = 4.dp),
            ) {
                IconButton(onClick = onToggleCollapse, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painterResource(if (card.collapsed) R.drawable.ic_chevron_right else R.drawable.ic_expand_more),
                        contentDescription = stringResource(if (card.collapsed) R.string.card_expand else R.string.card_collapse),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(stringResource(R.string.card_id, phrase.id), style = MetaStyle, color = scheme.onSurfaceVariant)
                phrase.messageDate?.let {
                    Text(" · ", style = MetaStyle, color = scheme.onSurfaceVariant)
                    val label = stringResource(R.string.card_date_search, it)
                    Text(
                        it,
                        style = MetaStyle,
                        color = scheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClickLabel = label, onClick = onDateClick)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                // Small icons to match the small header text; the pencil's glyph runs larger, so it is drawn 1dp smaller.
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(R.string.card_edit, phrase.id),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(R.string.card_delete, phrase.id),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
                if (card.collapsed) {
                    Text(
                        highlighted(phrase.target, phrase.targetMask),
                        style = TranslateStyle,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    TargetText(phrase, onTagClick, onWordLongPress)
                    // Running number in the bottom right corner, beside the last translate line.
                    // A small gap and an arrow set the translation apart from the target text.
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
                        Icon(
                            painterResource(R.drawable.ic_arrow_forward),
                            contentDescription = null,
                            tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .align(Alignment.Top)
                                .padding(top = 4.dp, end = 6.dp)
                                .size(13.dp),
                        )
                        Text(
                            highlighted(phrase.translate, phrase.translateMask, muted = true),
                            style = TranslateStyle,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        val seqLabel = stringResource(R.string.card_seq, card.seq)
                        Text(
                            card.seq.toString(),
                            style = MetaStyle,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .semantics { contentDescription = seqLabel },
                        )
                    }
                }
            }
        }
    }
}

private val samplePhrase = Phrase(
    1842, Lang.PL, "Zależy mi na tym projekcie.", "I care about this project.",
    "Zależy mi na", "11100", "11100", "2026-03-14",
)

@Preview
@Composable
private fun PhraseCardPreview() = FrapperTheme(Lang.PL) {
    Column(Modifier.padding(12.dp)) {
        PhraseCard(Card(samplePhrase, 3), {}, {})
        Spacer(Modifier.size(6.dp))
        PhraseCard(
            Card(samplePhrase.copy(id = 1841, target = "„Nie mam ochoty” — powiedziała.", targetMask = "11100"), 2, collapsed = true),
            {},
            {},
        )
    }
}
