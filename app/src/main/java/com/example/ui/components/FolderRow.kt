package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.ServerFolder
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers

@Composable
fun FolderRow(
    folder: ServerFolder,
    isSelected: Boolean,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onCopyPath: () -> Unit,
    modifier: Modifier = Modifier,
    colorIndex: Int = 0,
    horizontalPadding: Dp = FieldSyncTheme.spacing.screenPadding,
    showDivider: Boolean = false,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    var menuExpanded by remember { mutableStateOf(false) }

    val (accentColor, containerColor) = when (colorIndex % 4) {
        0 -> extColors.kpiTeal to extColors.kpiTealContainer
        1 -> extColors.kpiSky to extColors.kpiSkyContainer
        2 -> extColors.kpiAmber to extColors.kpiAmberContainer
        else -> extColors.pastelRoseAccent to extColors.pastelRoseSurface
    }

    val cardBackground = MaterialTheme.colorScheme.surface
    val cardBorder = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        extColors.border.copy(alpha = 0.75f)
    }
    val borderWidth = if (isSelected) 1.5.dp else spacing.borderWidth

    val imageLabel = if (folder.imageCount == 1) "1 JPG" else "${folder.imageCount} JPGs"
    val metadataLine = buildString {
        append(imageLabel)
        append(" • ")
        append(FieldSyncFormatters.formatBytes(folder.totalSizeBytes))
        append(" • ")
        append(FieldSyncFormatters.formatUpdatedTimestamp(folder.updatedAtMillis))
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        shape = RoundedCornerShape(18.dp),
        color = cardBackground,
        shadowElevation = 0.dp,
        border = BorderStroke(borderWidth, cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(
                    start = spacing.md,
                    end = spacing.xs,
                    top = spacing.md,
                    bottom = spacing.md,
                )
                .testTag("folder_row_${folder.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = stringResource(R.string.cd_folder_icon),
                    tint = accentColor,
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(spacing.md))

            Column(
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = extColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extColors.kpiSkyContainer,
                    ) {
                        Text(
                            text = "JPG",
                            style = MaterialTheme.typography.labelSmall,
                            color = extColors.kpiSky,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = metadataLine,
                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                    color = extColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .testTag("folder_menu_${folder.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MoreHoriz,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = extColors.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_open),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpen()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_rename),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DriveFileRenameOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.action_copy_path),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onCopyPath()
                        },
                    )
                }
            }
        }
    }
}
