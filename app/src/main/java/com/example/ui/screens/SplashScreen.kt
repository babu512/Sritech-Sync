package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    versionName: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = FieldSyncTheme.reducedMotion
    val extColors = FieldSyncTheme.colors
    val spacing = FieldSyncTheme.spacing

    LaunchedEffect(reducedMotion) {
        delay(if (reducedMotion) 180L else 680L)
        onFinished()
    }

    val logoDescription = stringResource(R.string.cd_app_logo)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
            .padding(spacing.xl),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Centered monochrome geometric folder + upload arrow logo mark in sky blue
            val strokeColor = MaterialTheme.colorScheme.primary
            Canvas(
                modifier = Modifier
                    .size(56.dp)
                    .semantics { contentDescription = logoDescription },
            ) {
                val strokePx = 3.2.dp.toPx()
                val w = size.width
                val h = size.height

                val folderPath = Path().apply {
                    moveTo(w * 0.12f, h * 0.24f)
                    lineTo(w * 0.40f, h * 0.24f)
                    lineTo(w * 0.49f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.34f)
                    lineTo(w * 0.88f, h * 0.80f)
                    lineTo(w * 0.12f, h * 0.80f)
                    close()
                }
                drawPath(
                    path = folderPath,
                    color = strokeColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Upward upload arrow centered inside the folder
                val arrowStart = Offset(w * 0.50f, h * 0.68f)
                val arrowTip = Offset(w * 0.50f, h * 0.46f)
                drawLine(
                    color = strokeColor,
                    start = arrowStart,
                    end = arrowTip,
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = strokeColor,
                    start = arrowTip,
                    end = Offset(w * 0.39f, h * 0.56f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = strokeColor,
                    start = arrowTip,
                    end = Offset(w * 0.61f, h * 0.56f),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            Spacer(modifier = Modifier.height(spacing.lg))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                color = extColors.textPrimary,
            )
        }

        Text(
            text = stringResource(R.string.app_version_format, versionName),
            style = MaterialTheme.typography.labelMedium.tabularNumbers(),
            color = extColors.textSecondary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = spacing.md),
        )
    }
}

@Preview(showBackground = true, name = "Splash Light")
@Composable
private fun SplashScreenLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        SplashScreen(versionName = "1.0", onFinished = {})
    }
}

@Preview(showBackground = true, name = "Splash Dark")
@Composable
private fun SplashScreenDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        SplashScreen(versionName = "1.0", onFinished = {})
    }
}
