package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActiveUploadMetrics
import com.example.data.model.FieldSyncFormatters
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers

@Composable
fun UploadBottomPanel(
    pendingCount: Int,
    pendingBytes: Long,
    metrics: ActiveUploadMetrics,
    onUpload: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            if (metrics.isUploading) {
                LinearProgressIndicator(
                    progress = { metrics.overallProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = extColors.border,
                )
            } else {
                HorizontalDivider(
                    thickness = spacing.borderWidth,
                    color = extColors.border,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = spacing.screenPadding,
                        vertical = spacing.md,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val summaryText = if (metrics.isUploading) {
                    "${metrics.completedCount} of ${metrics.totalCount} • ${FieldSyncFormatters.formatSpeed(metrics.bytesPerSecond)}"
                } else {
                    val fileWord = if (pendingCount == 1) "file" else "files"
                    "$pendingCount $fileWord • ${FieldSyncFormatters.formatBytes(pendingBytes)}"
                }

                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                    color = if (pendingCount == 0 && !metrics.isUploading) {
                        extColors.textSecondary
                    } else {
                        extColors.textPrimary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.md),
                )

                if (metrics.isUploading) {
                    OutlinedButton(
                        onClick = onCancel,
                        shape = FieldSyncTheme.shapes.button,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 104.dp, minHeight = spacing.minTouchTarget)
                            .testTag("upload_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = onUpload,
                        enabled = pendingCount > 0,
                        shape = FieldSyncTheme.shapes.button,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 104.dp, minHeight = spacing.minTouchTarget)
                            .testTag("upload_start_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_upload),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}
