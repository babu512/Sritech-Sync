package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Strict 4/8dp enterprise spacing scale: 4, 8, 12, 16, 24, 32
@Immutable
data class FieldSyncSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val screenPadding: Dp = 16.dp,
    val cardPadding: Dp = 16.dp,
    val borderWidth: Dp = 1.dp,
    val minTouchTarget: Dp = 48.dp,
    val gridGap: Dp = 2.dp,
)

val DefaultFieldSyncSpacing = FieldSyncSpacing()
