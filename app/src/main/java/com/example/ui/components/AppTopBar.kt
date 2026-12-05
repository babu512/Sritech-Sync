package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.model.ConnectionStatus
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers

@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isLarge: Boolean = false,
    connectionStatus: ConnectionStatus? = null,
    onNavigateBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors

    val headerBackground = if (isLarge) extColors.headerTint else MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(headerBackground)
            .statusBarsPadding(),
    ) {
        if (isLarge) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.screenPadding,
                        end = spacing.sm,
                        top = spacing.md,
                        bottom = spacing.md,
                    ),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.sm),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        color = extColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(spacing.sm))
                        val pillContainer = when (connectionStatus) {
                            is ConnectionStatus.Connected -> extColors.successContainer
                            is ConnectionStatus.Offline -> extColors.errorContainer
                            is ConnectionStatus.Checking -> extColors.warningContainer
                            null -> MaterialTheme.colorScheme.primaryContainer
                        }
                        val pillBorder = when (connectionStatus) {
                            is ConnectionStatus.Connected -> extColors.success.copy(alpha = 0.25f)
                            is ConnectionStatus.Offline -> extColors.error.copy(alpha = 0.25f)
                            is ConnectionStatus.Checking -> extColors.warning.copy(alpha = 0.25f)
                            null -> extColors.border
                        }
                        val pillTextColor = when (connectionStatus) {
                            is ConnectionStatus.Connected -> extColors.success
                            is ConnectionStatus.Offline -> extColors.error
                            is ConnectionStatus.Checking -> extColors.warning
                            null -> extColors.textSecondary
                        }

                        Surface(
                            shape = FieldSyncTheme.shapes.chip,
                            color = pillContainer,
                            border = BorderStroke(spacing.borderWidth, pillBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = spacing.sm,
                                    vertical = spacing.xs,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (connectionStatus != null) {
                                    StatusDot(status = connectionStatus)
                                    Spacer(modifier = Modifier.width(spacing.sm))
                                }
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                    color = pillTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = if (onNavigateBack != null) spacing.xs else spacing.screenPadding,
                        end = spacing.sm,
                        top = spacing.sm,
                        bottom = spacing.sm,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onNavigateBack != null) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(spacing.minTouchTarget)
                            .testTag("top_bar_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = extColors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(spacing.xs))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.sm),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = extColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                            color = extColors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
        }
        HorizontalDivider(
            thickness = spacing.borderWidth,
            color = extColors.border,
        )
    }
}
