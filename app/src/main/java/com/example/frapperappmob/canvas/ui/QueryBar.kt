package com.example.frapperappmob.canvas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.frapperappmob.R
import com.example.frapperappmob.core.ui.CompactField
import com.example.frapperappmob.core.ui.ControlShape
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.phrases.domain.Lang
import com.example.frapperappmob.phrases.domain.QueryMode
import com.example.frapperappmob.phrases.domain.QueryParser
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun QueryBar(
    modes: List<QueryMode>,
    mode: QueryMode,
    query: String,
    canRun: Boolean,
    onModeChange: (QueryMode) -> Unit,
    onQueryChange: (String) -> Unit,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
    dateCount: Int? = null,
    canGoNextDay: Boolean = false,
    onShiftDate: (Long) -> Unit = {},
    onDatePick: (LocalDate) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    // Like the web client, running a query drops the keyboard so the results are visible.
    val run = {
        focusManager.clearFocus()
        onRun()
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            // 8dp from the top bar, between the rows and down to the canvas toolbar.
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        ) {
            ModeTabs(modes, mode, onModeChange)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (mode == QueryMode.DATE) {
                    DateField(query, canGoNextDay, onShiftDate, onDatePick, Modifier.weight(1f))
                    RunButton(
                        dateCount?.let { stringResource(R.string.query_show_count, it) } ?: stringResource(R.string.query_show),
                        canRun,
                        run,
                        Modifier.padding(start = 8.dp),
                        // Room for a three-digit count from the start, so the button does not grow when it arrives.
                        reserve = stringResource(R.string.query_show_count, 999),
                    )
                    return@Row
                }
                val label = stringResource(R.string.query_label, mode.label)
                QueryField(
                    query = query,
                    mode = mode,
                    onQueryChange = onQueryChange,
                    onSearch = { if (canRun) run() },
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentDescription = label },
                )
                RunButton(stringResource(R.string.query_run), canRun, run, Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** Modes as plain text tabs sharing the width evenly; the selected one is underlined. */
@Composable
private fun ModeTabs(modes: List<QueryMode>, mode: QueryMode, onModeChange: (QueryMode) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // A small panel of its own, so the tabs stand out from the dark background.
    Row(
        Modifier
            .fillMaxWidth()
            .background(scheme.onSurface.copy(alpha = 0.07f), ControlShape)
            .selectableGroup(),
    ) {
        modes.forEach { m ->
            val selected = m == mode
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(ControlHeight)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onModeChange(m) }),
            ) {
                Text(
                    m.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    // Underline just below the text, as wide as the label.
                    modifier = Modifier.drawBehind {
                        if (selected) {
                            val h = 2.dp.toPx()
                            drawRect(scheme.primary, Offset(0f, size.height + 1.dp.toPx()), Size(size.width, h))
                        }
                    },
                )
            }
        }
    }
}

/** Height of the query field, Run and the date controls: the same as the PL/EN toggle. */
private val ControlHeight = 32.dp

@Composable
private fun RunButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reserve: String? = null,
) {
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides ControlHeight) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = ControlShape,
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = modifier.height(ControlHeight),
        ) {
            // An invisible [reserve] sets the width; the real label sits centered on top of it.
            Box(contentAlignment = Alignment.Center) {
                if (reserve != null) Text(reserve, modifier = Modifier.alpha(0f).clearAndSetSemantics {})
                Text(text)
            }
        }
    }
}

@Composable
private fun QueryField(
    query: String,
    mode: QueryMode,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) = CompactField(
    value = query,
    onValueChange = onQueryChange,
    height = ControlHeight,
    modifier = modifier,
    placeholder = stringResource(hintFor(mode)),
    keyboardOptions = KeyboardOptions(
        keyboardType = if (mode == QueryMode.COUNT || mode == QueryMode.ID) KeyboardType.Number else KeyboardType.Text,
        imeAction = ImeAction.Search,
        autoCorrectEnabled = false,
    ),
    keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    trailingIcon = if (query.isEmpty()) {
        null
    } else {
        {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides ControlHeight) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(ControlHeight)) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.query_clear), modifier = Modifier.size(18.dp))
                }
            }
        }
    },
)

private fun hintFor(mode: QueryMode) = when (mode) {
    QueryMode.TAG -> R.string.query_hint_tag
    QueryMode.TAIL -> R.string.query_hint_tail
    QueryMode.COUNT -> R.string.query_hint_count
    QueryMode.SLICE -> R.string.query_hint_slice
    QueryMode.DATE -> R.string.query_hint_date
    QueryMode.ID -> R.string.query_hint_id
}

/** Previous day · date (tap opens the picker) · next day. Future days can't be picked. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(
    iso: String,
    canGoNextDay: Boolean,
    onShiftDate: (Long) -> Unit,
    onDatePick: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    val content = MaterialTheme.colorScheme.onSurfaceVariant
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides ControlHeight) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        OutlinedIconButton(
            onClick = { onShiftDate(-1) },
            shape = ControlShape,
            border = border,
            modifier = Modifier.size(ControlHeight),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_left), stringResource(R.string.date_prev), tint = content)
        }
        OutlinedButton(
            onClick = { picking = true },
            shape = ControlShape,
            contentPadding = PaddingValues(horizontal = 12.dp),
            border = border,
            modifier = Modifier
                .weight(1f)
                .height(ControlHeight),
        ) {
            Text(iso, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_calendar), stringResource(R.string.date_pick), tint = content, modifier = Modifier.size(18.dp))
        }
        OutlinedIconButton(
            onClick = { onShiftDate(1) },
            enabled = canGoNextDay,
            shape = ControlShape,
            modifier = Modifier.size(ControlHeight),
            border = if (canGoNextDay) border else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Icon(painterResource(R.drawable.ic_chevron_right), stringResource(R.string.date_next))
        }
    }
    }
    if (picking) {
        val today = LocalDate.now()
        val state = rememberDatePickerState(
            initialSelectedDateMillis = QueryParser.parseDate(iso)?.toUtcMillis(),
            yearRange = 2000..today.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= today.toUtcMillis()
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    picking = false
                    state.selectedDateMillis?.let {
                        onDatePick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { picking = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        ) { DatePicker(state) }
    }
}

// The Material date picker works in UTC midnight millis.
private fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@Preview
@Composable
private fun QueryBarPreview() = FrapperTheme(Lang.PL) {
    QueryBar(QueryMode.entries, QueryMode.TAIL, "200:10", canRun = true, {}, {}, {})
}

@Preview
@Composable
private fun QueryBarDatePreview() = FrapperTheme(Lang.PL) {
    QueryBar(QueryMode.entries, QueryMode.DATE, "2026-03-13", canRun = true, {}, {}, {}, dateCount = 9)
}
