package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.UploadQueueItem
import com.example.data.model.UploadStatus
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueItemRow(
    item: UploadQueueItem,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canDismiss = item.status == UploadStatus.QUEUED || item.status == UploadStatus.FAILED
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart && canDismiss) {
                onRemove()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FieldSyncTheme.spacing.screenPadding, vertical = 5.dp),
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = canDismiss,
        backgroundContent = {
            val extColors = FieldSyncTheme.colors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(18.dp))
                    .background(extColors.errorContainer)
                    .padding(horizontal = FieldSyncTheme.spacing.screenPadding),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_item),
                    tint = extColors.error,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        content = {
            QueueItemRowContent(
                item = item,
                onRetry = onRetry,
                onRemove = onRemove,
            )
        },
    )
}

@Composable
private fun QueueItemRowContent(
    item: UploadQueueItem,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    val detailText = buildString {
        append(FieldSyncFormatters.formatBytes(item.sizeBytes))
        append(" • ")
        append(FieldSyncFormatters.formatResolution(item.widthPx, item.heightPx))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queue_item_${item.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp,
        border = BorderStroke(spacing.borderWidth, extColors.border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(extColors.kpiSkyContainer)
                        .border(
                            width = spacing.borderWidth,
                            color = extColors.border,
                            shape = RoundedCornerShape(14.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SubcomposeAsyncImage(
                        model = item.localUri,
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = extColors.kpiSky,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                }

                Spacer(modifier = Modifier.width(spacing.md))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.sm),
                ) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = extColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (item.requiresConversionToJpg) {
                                extColors.kpiAmberContainer
                            } else {
                                extColors.kpiSkyContainer
                            },
                        ) {
                            Text(
                                text = if (item.requiresConversionToJpg) {
                                    "${item.originalFormat} → JPG"
                                } else {
                                    "JPG"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (item.requiresConversionToJpg) {
                                    extColors.kpiAmber
                                } else {
                                    extColors.kpiSky
                                },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = extColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item.requiresConversionToJpg) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Original kept in /${item.originalFormat}/",
                            style = MaterialTheme.typography.labelSmall,
                            color = extColors.kpiTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Right status / circular action buttons matching reference "File Upload" cards
                when (item.status) {
                    UploadStatus.QUEUED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.detail_status_queued),
                                style = MaterialTheme.typography.labelMedium,
                                color = extColors.textSecondary,
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(extColors.errorContainer)
                                    .clickable(onClick = onRemove)
                                    .testTag("queue_remove_${item.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_remove_item),
                                    tint = extColors.error,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }

                    UploadStatus.UPLOADING -> {
                        val pct = (item.progress * 100f).toInt().coerceIn(0, 100)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { item.progress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = extColors.kpiSkyContainer,
                                strokeCap = StrokeCap.Round,
                            )
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                color = extColors.textPrimary,
                            )
                        }
                    }

                    UploadStatus.DONE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = stringResource(R.string.cd_upload_done),
                                tint = extColors.success,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.detail_status_done),
                                style = MaterialTheme.typography.labelMedium,
                                color = extColors.success,
                            )
                        }
                    }

                    UploadStatus.FAILED -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable(onClick = onRetry)
                                    .testTag("queue_retry_${item.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.action_retry),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(extColors.error)
                                    .clickable(onClick = onRemove)
                                    .testTag("queue_remove_${item.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_remove_item),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
