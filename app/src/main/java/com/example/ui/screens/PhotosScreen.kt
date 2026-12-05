package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.data.model.FieldSyncFormatters
import com.example.data.model.ServerFolder
import com.example.data.model.ServerImage
import com.example.ui.components.EmptyState
import com.example.ui.components.PillSearchBar
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers

data class WorkspaceAlbumCardModel(
    val folder: ServerFolder,
    val coverImageUrl: String?,
)

enum class PhotosViewMode {
    ALBUMS,
    ALL_JPGS,
}

@Composable
fun PhotosScreen(
    albums: List<WorkspaceAlbumCardModel>,
    allJpgImages: List<ServerImage>,
    onOpenAlbum: (ServerFolder) -> Unit,
    onOpenImageViewer: (List<ServerImage>, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    var mode by remember { mutableStateOf(PhotosViewMode.ALBUMS) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredAlbums = remember(albums, searchQuery) {
        if (searchQuery.isBlank()) {
            albums
        } else {
            albums.filter { it.folder.name.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }
    val filteredImages = remember(allJpgImages, searchQuery) {
        if (searchQuery.isBlank()) {
            allJpgImages
        } else {
            allJpgImages.filter { it.fileName.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = spacing.screenPadding),
    ) {
        Spacer(modifier = Modifier.height(spacing.md))

        Text(
            text = "Photos",
            style = MaterialTheme.typography.displaySmall,
            color = extColors.textPrimary,
        )

        Spacer(modifier = Modifier.height(spacing.md))

        PillSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search albums or JPG images",
        )

        Spacer(modifier = Modifier.height(spacing.md))

        // Rounded Pill Toggle Tabs (matching reference "Album" | "Timeline")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            PhotosModePill(
                label = "Albums",
                selected = mode == PhotosViewMode.ALBUMS,
                onClick = { mode = PhotosViewMode.ALBUMS },
                testTagName = "photos_tab_albums",
                modifier = Modifier.weight(1f),
            )
            PhotosModePill(
                label = "All JPGs",
                selected = mode == PhotosViewMode.ALL_JPGS,
                onClick = { mode = PhotosViewMode.ALL_JPGS },
                testTagName = "photos_tab_all_jpgs",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        when (mode) {
            PhotosViewMode.ALBUMS -> {
                if (filteredAlbums.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = "No photo albums",
                        hint = "Create a workspace and upload images to see albums here.",
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(bottom = 112.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("photos_albums_grid"),
                    ) {
                        items(
                            items = filteredAlbums,
                            key = { it.folder.id },
                        ) { album ->
                            AlbumPhotoCard(
                                album = album,
                                onClick = { onOpenAlbum(album.folder) },
                            )
                        }
                    }
                }
            }

            PhotosViewMode.ALL_JPGS -> {
                if (filteredImages.isEmpty()) {
                    EmptyState(
                        icon = Icons.Outlined.Image,
                        title = "No uploaded JPG images",
                        hint = "All uploaded and auto-converted JPG photos will appear here.",
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 112.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("photos_all_jpgs_grid"),
                    ) {
                        itemsIndexed(
                            items = filteredImages,
                            key = { _, img -> img.id },
                        ) { index, image ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenImageViewer(filteredImages, index) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(extColors.kpiSkyContainer),
                                ) {
                                    SubcomposeAsyncImage(
                                        model = image.thumbnailUrl,
                                        contentDescription = image.fileName,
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
                                                    modifier = Modifier.size(28.dp),
                                                )
                                            }
                                        },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(extColors.viewerOverlayScrim)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = "JPG",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extColors.viewerContent,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = image.fileName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = FieldSyncFormatters.formatBytes(image.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall.tabularNumbers(),
                                    color = extColors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotosModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier,
) {
    val extColors = FieldSyncTheme.colors
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName),
        shape = RoundedCornerShape(24.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, extColors.border),
        shadowElevation = if (selected) 2.dp else 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else extColors.textPrimary,
            )
        }
    }
}

@Composable
private fun AlbumPhotoCard(
    album: WorkspaceAlbumCardModel,
    onClick: () -> Unit,
) {
    val extColors = FieldSyncTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("album_card_${album.folder.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(extColors.kpiSkyContainer),
        ) {
            if (!album.coverImageUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = album.coverImageUrl,
                    contentDescription = album.folder.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        AlbumPlaceholderBox()
                    },
                )
            } else {
                AlbumPlaceholderBox()
            }

            // Translucent top-right count pill (exact reference detail!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(extColors.viewerOverlayScrim)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = album.folder.imageCount.toString(),
                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                    color = extColors.viewerContent,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = album.folder.name,
            style = MaterialTheme.typography.titleMedium,
            color = extColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = FieldSyncFormatters.formatUpdatedTimestamp(album.folder.updatedAtMillis),
            style = MaterialTheme.typography.labelSmall.tabularNumbers(),
            color = extColors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun AlbumPlaceholderBox() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FieldSyncTheme.colors.kpiSkyContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.PhotoLibrary,
            contentDescription = null,
            tint = FieldSyncTheme.colors.kpiSky,
            modifier = Modifier.size(34.dp),
        )
    }
}

@Preview(showBackground = true, name = "Photos Light")
@Composable
private fun PhotosScreenLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        PhotosScreen(
            albums = listOf(
                WorkspaceAlbumCardModel(
                    ServerFolder("1", "Inspection_North_Pier", "/UploadedImages/Inspection_North_Pier", 6, 15_420_000L, 1_764_945_120_000L),
                    null,
                ),
                WorkspaceAlbumCardModel(
                    ServerFolder("2", "Batch_Substation_04", "/UploadedImages/Batch_Substation_04", 4, 9_840_000L, 1_764_932_000_000L),
                    null,
                ),
            ),
            allJpgImages = emptyList(),
            onOpenAlbum = {},
            onOpenImageViewer = { _, _ -> },
        )
    }
}

@Preview(showBackground = true, name = "Photos Dark")
@Composable
private fun PhotosScreenDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        PhotosScreen(
            albums = listOf(
                WorkspaceAlbumCardModel(
                    ServerFolder("1", "Inspection_North_Pier", "/UploadedImages/Inspection_North_Pier", 6, 15_420_000L, 1_764_945_120_000L),
                    null,
                ),
            ),
            allJpgImages = emptyList(),
            onOpenAlbum = {},
            onOpenImageViewer = { _, _ -> },
        )
    }
}
