package com.example.frapperappmob.editor.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frapperappmob.R
import com.example.frapperappmob.core.ui.ControlShape
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.phrases.data.PhraseDraft
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.MaskUtils

@Composable
fun PhraseEditorScreen(
    onClose: () -> Unit,
    viewModel: PhraseEditorViewModel = viewModel(factory = PhraseEditorViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) { if (state.saved) onClose() }
    // Accents follow the phrase's language, not the current toggle.
    FrapperTheme(lang = state.lang) {
        PhraseEditorContent(
            state = state,
            onClose = onClose,
            onTargetChange = viewModel::onTargetChange,
            onTranslateChange = viewModel::onTranslateChange,
            onToggleTargetWord = viewModel::onToggleTargetWord,
            onToggleTranslateWord = viewModel::onToggleTranslateWord,
            onSave = viewModel::onSave,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhraseEditorContent(
    state: PhraseEditorUiState,
    onClose: () -> Unit,
    onTargetChange: (String) -> Unit,
    onTranslateChange: (String) -> Unit,
    onToggleTargetWord: (Int) -> Unit,
    onToggleTranslateWord: (Int) -> Unit,
    onSave: () -> Unit,
) {
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    val close = { if (state.dirty) showDiscard = true else onClose() }
    BackHandler(enabled = state.dirty, onBack = close)

    val scheme = MaterialTheme.colorScheme
    val top = FrapperTheme.colors
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.id == null) {
                            stringResource(R.string.editor_new_title)
                        } else {
                            stringResource(R.string.editor_edit_title, state.id)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = close) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.editor_close))
                    }
                },
                actions = {
                    Surface(
                        shape = ControlShape,
                        color = top.topBar,
                        contentColor = top.onTopBar,
                        border = BorderStroke(1.dp, top.onTopBar.copy(alpha = 0.6f)),
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        Text(
                            state.lang.code.uppercase(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                },
                expandedHeight = 48.dp,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = top.topBar,
                    titleContentColor = top.onTopBar,
                    navigationIconContentColor = top.onTopBar,
                    actionIconContentColor = top.onTopBar,
                ),
            )
        },
        bottomBar = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp),
            ) {
                OutlinedButton(onClick = close, shape = ControlShape, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
                Button(onClick = onSave, enabled = state.canSave, shape = ControlShape, modifier = Modifier.weight(1f)) {
                    Text(stringResource(if (state.saving) R.string.editor_saving else R.string.editor_save))
                }
            }
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            val fieldError = state.error as? EditorError.Field
            TextWithWords(
                label = stringResource(R.string.editor_target),
                text = state.target,
                mask = state.targetMask,
                error = fieldError?.takeUnless { it.translate }?.message,
                onTextChange = onTargetChange,
                onToggle = onToggleTargetWord,
                big = true,
            )
            TextWithWords(
                label = stringResource(R.string.editor_translation),
                text = state.translate,
                mask = state.translateMask,
                error = fieldError?.takeIf { it.translate }?.message,
                onTextChange = onTranslateChange,
                onToggle = onToggleTranslateWord,
                big = false,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.editor_tag_caption),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Surface(shape = RoundedCornerShape(8.dp), color = scheme.primaryContainer) {
                    Text(
                        state.tag.ifEmpty { stringResource(R.string.editor_tag_none) },
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            errorText(state.error)?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodyMedium) }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text(stringResource(R.string.settings_discard_title)) },
            text = {
                Text(
                    if (state.id == null) {
                        stringResource(R.string.editor_discard_new)
                    } else {
                        stringResource(R.string.editor_discard_edit, state.id)
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscard = false
                    onClose()
                }) { Text(stringResource(R.string.settings_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscard = false }) { Text(stringResource(R.string.settings_keep_editing)) }
            },
        )
    }
}

@Composable
private fun errorText(error: EditorError?): String? = when (error) {
    null, is EditorError.Field -> null
    EditorError.Unauthorized -> stringResource(R.string.editor_error_auth)
    EditorError.NotFound -> stringResource(R.string.editor_error_not_found)
    is EditorError.Http -> stringResource(R.string.editor_error_http, error.code)
    EditorError.Network -> stringResource(R.string.editor_error_network)
}

/** A text field and, under it, its words as chips; tapping a word toggles its highlight. */
@Composable
private fun TextWithWords(
    label: String,
    text: String,
    mask: String,
    error: String?,
    onTextChange: (String) -> Unit,
    onToggle: (Int) -> Unit,
    big: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            label = { Text(label) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            textStyle = if (big) MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp) else MaterialTheme.typography.bodyLarge,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = ControlShape,
            modifier = Modifier.fillMaxWidth(),
        )
        // 32dp touch targets instead of 48dp keep the chips tight (the person's call, as in the query bar).
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 32.dp) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MaskUtils.words(text).forEachIndexed { i, word ->
                    WordChip(word, on = mask.getOrNull(i) == '1', onClick = { onToggle(i) })
                }
            }
        }
    }
}

@Composable
private fun WordChip(word: String, on: Boolean, onClick: () -> Unit) {
    val colors = FrapperTheme.colors
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = ControlShape,
        color = if (on) colors.highlight else scheme.surfaceContainerLowest,
        contentColor = if (on) colors.onHighlight else scheme.onSurface,
        border = BorderStroke(1.dp, if (on) colors.highlightEdge else scheme.outlineVariant),
        modifier = Modifier.semantics {
            role = Role.Checkbox
            selected = on
        },
    ) {
        // Compact chip; the marker color and border show the state, so no check icon (keeps the width steady).
        Text(
            word,
            fontSize = 14.sp,
            fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Preview
@Composable
private fun PhraseEditorPreview() = FrapperTheme(Lang.PL) {
    val draft = PhraseDraft("Zależy mi na tym projekcie.", "I care about this project.", "11100", "11100")
    PhraseEditorContent(
        state = PhraseEditorUiState(
            lang = Lang.PL,
            id = 1842,
            target = draft.target,
            translate = draft.translate,
            targetMask = draft.targetMask,
            translateMask = draft.translateMask,
            original = draft,
        ),
        onClose = {},
        onTargetChange = {},
        onTranslateChange = {},
        onToggleTargetWord = {},
        onToggleTranslateWord = {},
        onSave = {},
    )
}
