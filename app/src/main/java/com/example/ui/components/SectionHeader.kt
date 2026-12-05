package com.example.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ui.theme.FieldSyncTheme

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = FieldSyncTheme.colors.textSecondary,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                top = spacing.xl,
                bottom = spacing.sm,
            ),
    )
}
