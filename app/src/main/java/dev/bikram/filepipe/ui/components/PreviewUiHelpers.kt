package dev.bikram.filepipe.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.bikram.filepipe.R
import dev.bikram.filepipe.domain.model.OperationMode
import dev.bikram.filepipe.domain.model.PreviewFileResult
import dev.bikram.filepipe.domain.model.PreviewSkipReason

private const val BYTES_PER_KB = 1024L
private const val BYTES_PER_MB = 1024L * 1024L
private const val BYTES_PER_GB = 1024L * 1024L * 1024L

/**
 * Summary line for a rule's Dry Run preview: counts only files that would actually be acted on,
 * and appends the skipped count when any rows would be skipped (e.g. "1 file would be moved, 1 skipped").
 */
@Composable
fun previewSummaryLine(
    files: List<PreviewFileResult>,
    operationMode: OperationMode,
): Pair<String, Color> {
    val skippedCount = files.count { it.wouldSkip }
    val affectedCount = files.size - skippedCount

    if (affectedCount == 0 && skippedCount > 0) {
        val text = pluralStringResource(R.plurals.preview_files_skipped_only, skippedCount, skippedCount)
        return text to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val actionText =
        pluralStringResource(
            when (operationMode) {
                OperationMode.MOVE -> R.plurals.preview_files_would_move
                OperationMode.COPY -> R.plurals.preview_files_would_copy
                OperationMode.DELETE -> R.plurals.preview_files_would_delete
            },
            affectedCount,
            affectedCount,
        )
    val text =
        if (skippedCount > 0) {
            stringResource(R.string.preview_files_summary_with_skipped, actionText, skippedCount)
        } else {
            actionText
        }
    val color =
        if (operationMode == OperationMode.DELETE) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        }
    return text to color
}

@Composable
fun previewSkipLabel(skipReason: PreviewSkipReason?): String =
    when (skipReason) {
        PreviewSkipReason.SHARED_SIDECAR -> stringResource(R.string.preview_would_skip_shared_sidecar)
        else -> stringResource(R.string.preview_would_skip)
    }

@Composable
fun formatPreviewFileSize(sizeBytes: Long): String {
    val safeBytes = sizeBytes.coerceAtLeast(0L)
    return when {
        safeBytes < BYTES_PER_KB -> stringResource(R.string.preview_file_size_bytes, safeBytes)
        safeBytes < BYTES_PER_MB -> stringResource(R.string.preview_file_size_kb, safeBytes / BYTES_PER_KB)
        safeBytes < BYTES_PER_GB -> stringResource(R.string.preview_file_size_mb, safeBytes / BYTES_PER_MB)
        else -> stringResource(R.string.preview_file_size_gb, safeBytes.toDouble() / BYTES_PER_GB)
    }
}
