package com.example.frapperappmob.settings.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.frapperappmob.BuildConfig
import com.example.frapperappmob.R
import com.example.frapperappmob.core.ui.CompactField
import com.example.frapperappmob.core.ui.ControlShape
import com.example.frapperappmob.core.ui.theme.FrapperTheme
import com.example.frapperappmob.phrases.data.LangStatsDto
import com.example.frapperappmob.phrases.data.StatsDto
import com.example.frapperappmob.phrases.domain.Lang
import java.text.NumberFormat

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.event) {
        when (state.event) {
            SettingsEvent.Saved -> if (state.firstRun) onDone() else onBack()
            SettingsEvent.SignedOut -> onSignedOut()
            null -> return@LaunchedEffect
        }
        viewModel.onEventHandled()
    }
    if (state.loaded) {
        SettingsContent(
            state = state,
            onBack = onBack,
            onBaseUrlChange = viewModel::onBaseUrlChange,
            onUsernameChange = viewModel::onUsernameChange,
            onPasswordChange = viewModel::onPasswordChange,
            onTest = viewModel::onTest,
            onSave = viewModel::onSave,
            onDebugChange = viewModel::onDebugChange,
            onSignOut = viewModel::onSignOut,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsContent(
    state: SettingsUiState,
    onBack: () -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTest: () -> Unit,
    onSave: () -> Unit,
    onDebugChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    var showSignOut by rememberSaveable { mutableStateOf(false) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val back = { if (state.dirty) showDiscard = true else onBack() }
    BackHandler(enabled = !state.firstRun && state.dirty) { showDiscard = true }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    if (!state.firstRun) {
                        IconButton(onClick = back) {
                            Icon(
                                painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.back),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                expandedHeight = 48.dp,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.firstRun) {
                Text(
                    stringResource(R.string.settings_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Field(stringResource(R.string.settings_url)) {
                CompactField(
                    value = state.baseUrl,
                    onValueChange = onBaseUrlChange,
                    height = FieldHeight,
                    placeholder = stringResource(R.string.settings_url_placeholder),
                    isError = state.urlError,
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(if (state.urlError) R.string.settings_url_error else R.string.settings_url_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.urlError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Field(stringResource(R.string.settings_username)) {
                CompactField(
                    value = state.username,
                    onValueChange = onUsernameChange,
                    height = FieldHeight,
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Field(stringResource(R.string.settings_password)) {
                CompactField(
                    value = state.password,
                    onValueChange = onPasswordChange,
                    height = FieldHeight,
                    enabled = !state.busy,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }, modifier = Modifier.size(FieldHeight)) {
                            Icon(
                                painterResource(if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                                contentDescription = stringResource(
                                    if (passwordVisible) R.string.settings_hide_password else R.string.settings_show_password,
                                ),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onTest,
                    enabled = state.canTest,
                    shape = ControlShape,
                    modifier = Modifier.weight(1f).height(FieldHeight),
                ) { Text(stringResource(R.string.settings_test)) }
                Button(
                    onClick = onSave,
                    enabled = state.canSave,
                    shape = ControlShape,
                    modifier = Modifier.weight(1f).height(FieldHeight),
                ) {
                    Text(stringResource(if (state.firstRun) R.string.settings_save_continue else R.string.settings_save))
                }
            }

            StatusCard(state)

            if (!state.firstRun && !state.dirty && state.status == ConnectionStatus.Idle) {
                Text(
                    stringResource(R.string.settings_nothing_changed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_debug), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        stringResource(
                            if (state.firstRun) R.string.settings_debug_detail else R.string.settings_debug_detail_menu,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // The stock switch is 52x32dp; scaled to sit with the 40dp controls.
                Switch(checked = state.debug, onCheckedChange = onDebugChange, modifier = Modifier.scale(0.8f))
            }

            if (!state.firstRun) {
                OutlinedButton(
                    onClick = { showSignOut = true },
                    shape = ControlShape,
                    modifier = Modifier.fillMaxWidth().height(FieldHeight),
                ) {
                    Text(stringResource(R.string.settings_sign_out), color = MaterialTheme.colorScheme.error)
                }
            }

            Column(Modifier.padding(top = 8.dp)) {
                Text(
                    stringResource(R.string.settings_about).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(stringResource(R.string.settings_about_app), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text(stringResource(R.string.settings_discard_title)) },
            text = { Text(stringResource(R.string.settings_discard_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscard = false
                    onBack()
                }) { Text(stringResource(R.string.settings_discard)) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscard = false }) {
                    Text(stringResource(R.string.settings_keep_editing))
                }
            },
        )
    }
    if (showSignOut) {
        AlertDialog(
            onDismissRequest = { showSignOut = false },
            title = { Text(stringResource(R.string.settings_sign_out_title)) },
            text = { Text(stringResource(R.string.settings_sign_out_text)) },
            confirmButton = {
                TextButton(onClick = {
                    showSignOut = false
                    onSignOut()
                }) { Text(stringResource(R.string.settings_sign_out), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showSignOut = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun StatusCard(state: SettingsUiState) {
    val colors = FrapperTheme.colors
    val scheme = MaterialTheme.colorScheme
    val number = NumberFormat.getIntegerInstance()
    data class Look(val icon: Int?, val fg: Color, val bg: Color, val title: String, val detail: String?)

    val look = when (val s = state.status) {
        ConnectionStatus.Idle -> if (state.dirty) {
            Look(
                R.drawable.ic_info, scheme.onSurfaceVariant, scheme.surfaceContainerHighest,
                stringResource(R.string.settings_status_not_saved),
                stringResource(R.string.settings_status_not_saved_detail),
            )
        } else {
            null
        }
        ConnectionStatus.Testing -> Look(
            null, scheme.onSurfaceVariant, scheme.surfaceContainerHighest,
            stringResource(R.string.settings_status_testing), null,
        )
        is ConnectionStatus.Connected -> Look(
            R.drawable.ic_check_circle, colors.success, colors.successContainer,
            stringResource(R.string.settings_status_connected), null,
        )
        ConnectionStatus.WrongCredentials -> Look(
            R.drawable.ic_error, scheme.error, scheme.errorContainer,
            stringResource(R.string.settings_status_wrong),
            stringResource(R.string.settings_status_wrong_detail),
        )
        ConnectionStatus.Unreachable -> Look(
            R.drawable.ic_error, scheme.error, scheme.errorContainer,
            stringResource(R.string.settings_status_unreachable),
            stringResource(R.string.settings_status_unreachable_detail),
        )
        is ConnectionStatus.ServerError -> Look(
            R.drawable.ic_error, scheme.error, scheme.errorContainer,
            stringResource(R.string.settings_status_server_error),
            stringResource(R.string.settings_status_server_error_detail, s.code),
        )
    } ?: return

    Surface(
        color = look.bg,
        shape = ControlShape,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            if (look.icon == null) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = look.fg)
            } else {
                Icon(painterResource(look.icon), contentDescription = null, tint = look.fg, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(look.title, style = MaterialTheme.typography.titleSmall, color = look.fg)
                look.detail?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                (state.status as? ConnectionStatus.Connected)?.stats?.let { stats ->
                    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        StatsRow("", stringResource(R.string.stats_phrases), stringResource(R.string.stats_max_id), header = true)
                        StatsRow("PL", number.format(stats.pl.count), number.format(stats.pl.maxId))
                        StatsRow("EN", number.format(stats.en.count), number.format(stats.en.maxId))
                    }
                }
            }
        }
    }
}

/** Phrase count and highest ID per language, from `/stats` (it used to be a menu item of its own). */
@Composable
private fun StatsRow(lang: String, count: String, maxId: String, header: Boolean = false) {
    val style = if (header) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium
    val color = if (header) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
    Row(Modifier.fillMaxWidth()) {
        Text(lang, style = style.copy(fontWeight = FontWeight.Medium), color = color, modifier = Modifier.weight(0.6f))
        Text(count, style = style, color = color, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        Text(maxId, style = style, color = color, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

/** A small label over its field, instead of the tall floating label of OutlinedTextField. */
@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

private val FieldHeight = 40.dp

@Composable
private fun PreviewContent(state: SettingsUiState, lang: Lang = Lang.PL) {
    FrapperTheme(lang = lang) {
        SettingsContent(state, {}, {}, {}, {}, {}, {}, {}, {})
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsFirstRunPreview() = PreviewContent(SettingsUiState(firstRun = true, loaded = true))

@Preview(showBackground = true)
@Composable
private fun SettingsConnectedPreview() = PreviewContent(
    SettingsUiState(
        firstRun = false,
        loaded = true,
        baseUrl = "https://frapper.example.com",
        username = "reader",
        password = "password",
        status = ConnectionStatus.Connected(StatsDto(LangStatsDto(1240, 2000), LangStatsDto(310, 400))),
        debug = true,
    ),
    lang = Lang.EN,
)

@Preview(showBackground = true)
@Composable
private fun SettingsUnreachablePreview() = PreviewContent(
    SettingsUiState(
        firstRun = true,
        loaded = true,
        baseUrl = "http://frapper.example",
        username = "reader",
        password = "password",
        urlError = true,
        status = ConnectionStatus.Unreachable,
    ),
)
