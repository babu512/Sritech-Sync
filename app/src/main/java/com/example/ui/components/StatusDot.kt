package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ConnectionStatus
import com.example.ui.theme.FieldSyncTheme

@Composable
fun StatusDot(
    status: ConnectionStatus,
    modifier: Modifier = Modifier,
) {
    val extColors = FieldSyncTheme.colors
    val color = when (status) {
        is ConnectionStatus.Connected -> extColors.success
        is ConnectionStatus.Checking -> extColors.warning
        is ConnectionStatus.Offline -> extColors.error
    }
    val description = when (status) {
        is ConnectionStatus.Connected -> stringResource(R.string.cd_status_connected)
        is ConnectionStatus.Checking -> stringResource(R.string.cd_status_checking)
        is ConnectionStatus.Offline -> stringResource(R.string.cd_status_offline)
    }

    Box(
        modifier = modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(color)
            .semantics { contentDescription = description },
    )
}
