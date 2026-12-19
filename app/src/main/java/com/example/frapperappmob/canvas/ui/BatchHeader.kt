package com.example.frapperappmob.canvas.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.frapperappmob.R
import com.example.frapperappmob.canvas.domain.Batch
import com.example.frapperappmob.canvas.domain.BatchStatus
import com.example.frapperappmob.phrases.domain.QueryMode

private val HeaderStyle = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)

/** Batch label plus, for empty or failed batches, a quiet dashed box. Cards are drawn by the caller. */
@Composable
fun BatchHeader(batch: Batch, retryEnabled: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val mode = if (batch.created) stringResource(R.string.batch_new) else batch.mode.label
    val base = stringResource(R.string.batch_label, batch.lang.code.uppercase(), mode, batch.desc)
    val label = when (val s = batch.status) {
        is BatchStatus.Results if batch.shuffled -> stringResource(R.string.batch_shuffled, s.cards.size)
        BatchStatus.Loading -> stringResource(R.string.batch_label_suffix, base, stringResource(R.string.batch_loading))
        is BatchStatus.Results -> stringResource(
            R.string.batch_label_suffix,
            base,
            pluralStringResource(R.plurals.batch_results, s.cards.size, s.cards.size),
        )
        else -> base
    }
    Column(modifier.fillMaxWidth()) {
        Text(
            label,
            style = HeaderStyle,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        )
        when (val s = batch.status) {
            BatchStatus.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 4.dp))
            is BatchStatus.Results -> Unit
            BatchStatus.NotFound -> QuietBox(
                stringResource(R.string.batch_not_found),
                stringResource(
                    if (batch.mode == QueryMode.TAG) R.string.batch_not_found_tag else R.string.batch_not_found_other,
                ),
            )
            BatchStatus.Invalid -> QuietBox(stringResource(R.string.batch_invalid), invalidHint(batch.mode))
            is BatchStatus.Error -> QuietBox(
                stringResource(R.string.batch_error, s.code),
                s.message ?: stringResource(R.string.batch_error_detail),
                onRetry.takeIf { retryEnabled },
            )
            BatchStatus.NetworkError -> QuietBox(
                stringResource(R.string.batch_network),
                stringResource(R.string.batch_network_detail),
                onRetry.takeIf { retryEnabled },
            )
        }
    }
}

@Composable
private fun invalidHint(mode: QueryMode): String? = when (mode) {
    QueryMode.TAIL -> stringResource(R.string.batch_invalid_tail)
    QueryMode.COUNT -> stringResource(R.string.batch_invalid_count)
    QueryMode.SLICE -> stringResource(R.string.batch_invalid_slice)
    QueryMode.ID -> stringResource(R.string.batch_invalid_id)
    QueryMode.DATE -> stringResource(R.string.batch_invalid_date)
    QueryMode.TAG -> null
}

@Composable
private fun QuietBox(title: String, detail: String?, onRetry: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val outline = scheme.outline
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .drawBehind {
                drawRoundRect(
                    color = outline,
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant) }
        }
        if (onRetry != null) {
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onRetry) { Text(stringResource(R.string.batch_retry)) }
        }
    }
}
