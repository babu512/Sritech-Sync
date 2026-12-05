package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.ServerImage
import com.example.ui.theme.FieldSyncMotion
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.MonospaceLabelStyle
import com.example.ui.theme.tabularNumbers
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerScreen(
    images: List<ServerImage>,
    initialIndex: Int,
    onNavigateBack: () -> Unit,
    onCopyServerPath: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    val reducedMotion = FieldSyncTheme.reducedMotion

    if (images.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(extColors.viewerBackground),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.detail_server_empty_title),
                style = MaterialTheme.typography.bodyMedium,
                color = extColors.viewerContent,
            )
        }
        return
    }

    val safeInitial = initialIndex.coerceIn(0, images.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial) { images.size }
    var showOverlay by remember { mutableStateOf(true) }
    var showInfoSheet by remember { mutableStateOf(false) }

    val currentImage = images[pagerState.currentPage]

    // Auto-hide top chrome after 3.5 seconds when info sheet is closed
    LaunchedEffect(showOverlay, showInfoSheet, pagerState.currentPage) {
        if (showOverlay && !showInfoSheet) {
            delay(3500L)
            showOverlay = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(extColors.viewerBackground),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("image_viewer_pager"),
        ) { page ->
            val img = images[page]
            var scale by remember(page) { mutableFloatStateOf(1f) }
            var offset by remember(page) { mutableStateOf(Offset.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(page) {
                        detectTapGestures(
                            onTap = { showOverlay = !showOverlay },
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                            },
                        )
                    }
                    .pointerInput(page) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) {
                                Offset(
                                    x = (offset.x + pan.x).coerceIn(-600f * newScale, 600f * newScale),
                                    y = (offset.y + pan.y).coerceIn(-600f * newScale, 600f * newScale),
                                )
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                SubcomposeAsyncImage(
                    model = img.fullUrl,
                    contentDescription = img.fileName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y,
                        ),
                    error = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = extColors.viewerContent.copy(alpha = 0.6f),
                                modifier = Modifier.size(48.dp),
                            )
                        }
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = showOverlay,
            enter = fadeIn(FieldSyncMotion.spec(reducedMotion)),
            exit = fadeOut(FieldSyncMotion.spec(reducedMotion)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extColors.viewerOverlayScrim)
                    .statusBarsPadding()
                    .padding(horizontal = spacing.xs, vertical = spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .testTag("viewer_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = extColors.viewerContent,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = spacing.sm),
                ) {
                    Text(
                        text = currentImage.fileName,
                        style = MaterialTheme.typography.titleMedium,
                        color = extColors.viewerContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / ${images.size}",
                        style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                        color = extColors.viewerContent.copy(alpha = 0.78f),
                    )
                }

                IconButton(
                    onClick = { showInfoSheet = true },
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .testTag("viewer_info_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.cd_image_info),
                        tint = extColors.viewerContent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    if (showInfoSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showInfoSheet = false },
            sheetState = sheetState,
            shape = FieldSyncTheme.shapes.sheet,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            ImageInfoSheetContent(
                image = currentImage,
                onCopyPath = {
                    onCopyServerPath(currentImage.serverPath)
                    showInfoSheet = false
                },
            )
        }
    }
}

@Composable
private fun ImageInfoSheetContent(
    image: ServerImage,
    onCopyPath: () -> Unit,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                bottom = spacing.xl,
            ),
    ) {
        Text(
            text = stringResource(R.string.viewer_info_title),
            style = MaterialTheme.typography.titleLarge,
            color = extColors.textPrimary,
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = image.fileName,
            style = MaterialTheme.typography.bodyMedium,
            color = extColors.textSecondary,
        )

        Spacer(modifier = Modifier.height(spacing.lg))
        HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)

        MetadataRow(
            label = stringResource(R.string.viewer_info_size),
            value = FieldSyncFormatters.formatBytes(image.sizeBytes),
        )
        MetadataRow(
            label = stringResource(R.string.viewer_info_resolution),
            value = FieldSyncFormatters.formatResolution(image.widthPx, image.heightPx),
        )
        MetadataRow(
            label = stringResource(R.string.viewer_info_uploaded),
            value = FieldSyncFormatters.formatUpdatedTimestamp(image.uploadedAtMillis),
        )

        Spacer(modifier = Modifier.height(spacing.md))

        Text(
            text = stringResource(R.string.viewer_info_server_path),
            style = MaterialTheme.typography.labelMedium,
            color = extColors.textSecondary,
        )
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = image.serverPath,
            style = MonospaceLabelStyle,
            color = extColors.textPrimary,
        )

        Spacer(modifier = Modifier.height(spacing.lg))

        OutlinedButton(
            onClick = onCopyPath,
            shape = FieldSyncTheme.shapes.button,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = spacing.minTouchTarget)
                .testTag("viewer_copy_path_button"),
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(spacing.sm))
            Text(
                text = stringResource(R.string.action_copy_path),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = extColors.textSecondary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                color = extColors.textPrimary,
            )
        }
        HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)
    }
}

private val PreviewViewerImages = listOf(
    ServerImage(
        id = "img-1",
        folderId = "fld-1",
        fileName = "IMG_NP_0104.jpg",
        thumbnailUrl = "",
        fullUrl = "",
        sizeBytes = 2_516_582L,
        widthPx = 4000,
        heightPx = 3000,
        uploadedAtMillis = 1_764_945_120_000L,
        serverPath = "/UploadedImages/Inspection_North_Pier/IMG_NP_0104.jpg",
    ),
)

@Preview(showBackground = true, name = "Image Viewer Light")
@Composable
private fun ImageViewerLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        ImageViewerScreen(
            images = PreviewViewerImages,
            initialIndex = 0,
            onNavigateBack = {},
            onCopyServerPath = {},
        )
    }
}

@Preview(showBackground = true, name = "Image Viewer Dark")
@Composable
private fun ImageViewerDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        ImageViewerScreen(
            images = PreviewViewerImages,
            initialIndex = 0,
            onNavigateBack = {},
            onCopyServerPath = {},
        )
    }
}
