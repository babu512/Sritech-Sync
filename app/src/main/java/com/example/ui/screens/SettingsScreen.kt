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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppSettings
import com.example.data.model.ConnectionTestResult
import com.example.data.model.ThemePreference
import com.example.ui.components.CircularIconAction
import com.example.ui.theme.FieldSyncTheme
import com.example.ui.theme.tabularNumbers
import kotlin.math.roundToInt

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isTestingConnection: Boolean = false,
    val testResult: ConnectionTestResult? = null,
    val appVersion: String = "1.0",
    val serverVersion: String = "—",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onServerHostChange: (String) -> Unit,
    onServerPortChange: (String) -> Unit,
    onAccessTokenChange: (String) -> Unit,
    onDemoModeChange: (Boolean) -> Unit,
    onTestConnection: () -> Unit,
    onCompressImagesChange: (Boolean) -> Unit,
    onCompressionQualityChange: (Int) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onParallelUploadsChange: (Int) -> Unit,
    onThemePreferenceChange: (ThemePreference) -> Unit,
    showBackButton: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    val settings = uiState.settings

    var hostInput by remember(settings.serverHost) { mutableStateOf(settings.serverHost) }
    var portInput by remember(settings.serverPort) { mutableStateOf(settings.serverPort.toString()) }
    var tokenInput by remember(settings.accessToken) { mutableStateOf(settings.accessToken) }
    var tokenVisible by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = if (!showBackButton) Modifier.padding(bottom = 84.dp) else Modifier,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = spacing.screenPadding,
                end = spacing.screenPadding,
                top = spacing.md,
                bottom = if (showBackButton) spacing.xxl else 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.lg),
        ) {
            // Clean Header Row
            item(key = "settings_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    if (showBackButton) {
                        CircularIconAction(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("settings_back_button"),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_title),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 26.sp,
                                lineHeight = 32.sp,
                            ),
                            color = extColors.textPrimary,
                        )
                        Text(
                            text = "Server connection & Mandatory JPG upload rules",
                            style = MaterialTheme.typography.bodySmall,
                            color = extColors.textSecondary,
                        )
                    }
                }
            }

            // Hero Server Card (matching reference top-right card with white pill + arrow circle)
            item(key = "settings_server_hero") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = extColors.pastelHeroSky,
                    border = BorderStroke(1.dp, extColors.kpiSky.copy(alpha = 0.22f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDone,
                                    contentDescription = null,
                                    tint = extColors.kpiSky,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(spacing.md))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Upload Endpoint",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extColors.textSecondary,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${stringResource(R.string.app_name)} Server",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = extColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary,
                                    ) {
                                        Text(
                                            text = if (settings.useDemoMode) "Local" else "Live",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${settings.serverHost}:${settings.serverPort} • JPG Required",
                                    style = MaterialTheme.typography.labelMedium.tabularNumbers(),
                                    color = extColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.lg))

                        // White pill CTA with circular arrow button (reference pattern)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(28.dp))
                                .clickable(enabled = !uiState.isTestingConnection, onClick = onTestConnection)
                                .testTag("settings_test_connection_button"),
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (uiState.isTestingConnection) {
                                        "Testing connection…"
                                    } else {
                                        stringResource(R.string.action_test_connection)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extColors.textPrimary,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(extColors.dockBackground),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (uiState.isTestingConnection) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = stringResource(R.string.action_test_connection),
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        uiState.testResult?.let { result ->
                            Spacer(modifier = Modifier.height(spacing.md))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("settings_connection_result"),
                                ) {
                                    Icon(
                                        imageVector = if (result.success) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.ErrorOutline
                                        },
                                        contentDescription = null,
                                        tint = if (result.success) extColors.success else extColors.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = result.message,
                                        style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                                        color = if (result.success) extColors.success else extColors.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // CONNECTION CARD
            item(key = "card_connection") {
                SettingsCardContainer(
                    icon = Icons.Outlined.Dns,
                    iconTint = extColors.kpiSky,
                    iconBg = extColors.kpiSkyContainer,
                    title = "Server Connection",
                    subtitle = "Configure host IP, port & local storage",
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                        verticalArrangement = Arrangement.spacedBy(spacing.md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        ) {
                            OutlinedTextField(
                                value = hostInput,
                                onValueChange = {
                                    hostInput = it
                                    onServerHostChange(it)
                                },
                                label = { Text(stringResource(R.string.settings_server_address)) },
                                placeholder = { Text(stringResource(R.string.settings_server_address_placeholder)) },
                                singleLine = true,
                                shape = FieldSyncTheme.shapes.input,
                                modifier = Modifier
                                    .weight(2f)
                                    .testTag("settings_host_input"),
                            )
                            OutlinedTextField(
                                value = portInput,
                                onValueChange = { value ->
                                    val digits = value.filter { it.isDigit() }.take(5)
                                    portInput = digits
                                    onServerPortChange(digits)
                                },
                                label = { Text(stringResource(R.string.settings_port)) },
                                placeholder = { Text(stringResource(R.string.settings_port_placeholder)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = FieldSyncTheme.shapes.input,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_port_input"),
                            )
                        }

                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = {
                                tokenInput = it
                                onAccessTokenChange(it)
                            },
                            label = { Text(stringResource(R.string.settings_access_token)) },
                            placeholder = { Text(stringResource(R.string.settings_access_token_placeholder)) },
                            singleLine = true,
                            visualTransformation = if (tokenVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { tokenVisible = !tokenVisible },
                                    modifier = Modifier.size(spacing.minTouchTarget),
                                ) {
                                    Icon(
                                        imageVector = if (tokenVisible) {
                                            Icons.Outlined.VisibilityOff
                                        } else {
                                            Icons.Outlined.Visibility
                                        },
                                        contentDescription = stringResource(R.string.cd_toggle_token),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            },
                            shape = FieldSyncTheme.shapes.input,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_token_input"),
                        )
                    }

                    HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_demo_mode),
                        subtitle = stringResource(R.string.settings_demo_mode_desc),
                        checked = settings.useDemoMode,
                        onCheckedChange = onDemoModeChange,
                        testTagName = "settings_demo_mode_switch",
                    )
                }
            }

            // IMAGE UPLOAD PIPELINE CARD
            item(key = "card_upload") {
                SettingsCardContainer(
                    icon = Icons.Outlined.PhotoCamera,
                    iconTint = extColors.kpiTeal,
                    iconBg = extColors.kpiTealContainer,
                    title = "Image Upload & JPG Engine",
                    subtitle = "Auto-convert non-JPG photos & archive originals",
                ) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_compress_images),
                        subtitle = stringResource(R.string.settings_compress_images_desc),
                        checked = settings.compressImages,
                        onCheckedChange = onCompressImagesChange,
                        testTagName = "settings_compress_switch",
                    )

                    HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = spacing.lg, vertical = spacing.md),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_quality),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (settings.compressImages) extColors.textPrimary else extColors.textDisabled,
                            )
                            Text(
                                text = "${settings.compressionQuality}%",
                                style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                                color = if (settings.compressImages) MaterialTheme.colorScheme.primary else extColors.textDisabled,
                            )
                        }
                        Slider(
                            value = settings.compressionQuality.toFloat(),
                            onValueChange = { onCompressionQualityChange(it.roundToInt()) },
                            valueRange = 40f..100f,
                            steps = 11,
                            enabled = settings.compressImages,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_quality_slider"),
                        )
                    }

                    HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_wifi_only),
                        subtitle = stringResource(R.string.settings_wifi_only_desc),
                        checked = settings.wifiOnly,
                        onCheckedChange = onWifiOnlyChange,
                        testTagName = "settings_wifi_only_switch",
                    )

                    HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_parallel_uploads),
                            style = MaterialTheme.typography.titleMedium,
                            color = extColors.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(spacing.sm))
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            (1..4).forEachIndexed { idx, count ->
                                SegmentedButton(
                                    selected = settings.parallelUploads == count,
                                    onClick = { onParallelUploadsChange(count) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = 4,
                                        baseShape = FieldSyncTheme.shapes.button,
                                    ),
                                    border = SegmentedButtonDefaults.borderStroke(
                                        color = extColors.border,
                                        width = spacing.borderWidth,
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                        inactiveContentColor = extColors.textSecondary,
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = spacing.minTouchTarget)
                                        .testTag("settings_parallel_$count"),
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelLarge.tabularNumbers(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // APPEARANCE CARD
            item(key = "card_appearance") {
                SettingsCardContainer(
                    icon = Icons.Outlined.Palette,
                    iconTint = extColors.kpiIndigo,
                    iconBg = extColors.kpiIndigoContainer,
                    title = "Appearance",
                    subtitle = "White & Sky Blue light theme or dark mode",
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                    ) {
                        val themeOptions = listOf(
                            ThemePreference.SYSTEM to stringResource(R.string.settings_theme_system),
                            ThemePreference.LIGHT to stringResource(R.string.settings_theme_light),
                            ThemePreference.DARK to stringResource(R.string.settings_theme_dark),
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themeOptions.forEachIndexed { idx, (pref, label) ->
                                SegmentedButton(
                                    selected = settings.themePreference == pref,
                                    onClick = { onThemePreferenceChange(pref) },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = themeOptions.size,
                                        baseShape = FieldSyncTheme.shapes.button,
                                    ),
                                    border = SegmentedButtonDefaults.borderStroke(
                                        color = extColors.border,
                                        width = spacing.borderWidth,
                                    ),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        inactiveContainerColor = MaterialTheme.colorScheme.surface,
                                        inactiveContentColor = extColors.textSecondary,
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = spacing.minTouchTarget)
                                        .testTag("settings_theme_${pref.name.lowercase()}"),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ABOUT CARD
            item(key = "card_about") {
                SettingsCardContainer(
                    icon = Icons.Outlined.Info,
                    iconTint = extColors.kpiAmber,
                    iconBg = extColors.kpiAmberContainer,
                    title = "About ${stringResource(R.string.app_name)}",
                    subtitle = "App diagnostics & open-source notices",
                ) {
                    AboutValueRow(
                        label = stringResource(R.string.settings_app_version),
                        value = uiState.appVersion,
                    )
                    HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)
                    AboutValueRow(
                        label = stringResource(R.string.settings_server_version),
                        value = uiState.serverVersion,
                    )
                    HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = spacing.minTouchTarget)
                            .clickable { showLicensesDialog = true }
                            .padding(horizontal = spacing.lg, vertical = spacing.md)
                            .testTag("settings_licenses_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_licenses),
                            style = MaterialTheme.typography.titleMedium,
                            color = extColors.textPrimary,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = extColors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            shape = FieldSyncTheme.shapes.card,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = stringResource(R.string.settings_licenses),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = "${stringResource(R.string.app_name)} uses open-source libraries under the Apache 2.0 License:\n\n• AndroidX Jetpack Compose & Material 3\n• Room Persistence Library & Preferences DataStore\n• Retrofit, OkHttp & Moshi\n• Coil Image Loading\n• Inter & JetBrains Mono Fonts (SIL OFL)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extColors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { showLicensesDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun SettingsCardContainer(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extColors.border),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = extColors.textPrimary,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = extColors.textSecondary,
                    )
                }
            }
            HorizontalDivider(thickness = spacing.borderWidth, color = extColors.border)
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = spacing.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = extColors.textPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = extColors.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTagName),
        )
    }
}

@Composable
private fun AboutValueRow(
    label: String,
    value: String,
) {
    val spacing = FieldSyncTheme.spacing
    val extColors = FieldSyncTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = spacing.minTouchTarget)
            .padding(horizontal = spacing.lg, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = extColors.textPrimary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabularNumbers(),
            color = extColors.textSecondary,
        )
    }
}

@Preview(showBackground = true, name = "Settings Light")
@Composable
private fun SettingsScreenLightPreview() {
    FieldSyncTheme(darkTheme = false) {
        SettingsScreen(
            uiState = SettingsUiState(
                testResult = ConnectionTestResult(
                    success = true,
                    latencyMs = 14,
                    serverVersion = "2.1.0",
                    message = "Connected • 14 ms (v2.1.0)",
                ),
                serverVersion = "2.1.0",
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onServerHostChange = {},
            onServerPortChange = {},
            onAccessTokenChange = {},
            onDemoModeChange = {},
            onTestConnection = {},
            onCompressImagesChange = {},
            onCompressionQualityChange = {},
            onWifiOnlyChange = {},
            onParallelUploadsChange = {},
            onThemePreferenceChange = {},
        )
    }
}

@Preview(showBackground = true, name = "Settings Dark")
@Composable
private fun SettingsScreenDarkPreview() {
    FieldSyncTheme(darkTheme = true) {
        SettingsScreen(
            uiState = SettingsUiState(
                testResult = ConnectionTestResult(
                    success = false,
                    message = "Can't reach the server. Check that the phone and PC are on the same Wi-Fi.",
                ),
                serverVersion = "—",
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onServerHostChange = {},
            onServerPortChange = {},
            onAccessTokenChange = {},
            onDemoModeChange = {},
            onTestConnection = {},
            onCompressImagesChange = {},
            onCompressionQualityChange = {},
            onWifiOnlyChange = {},
            onParallelUploadsChange = {},
            onThemePreferenceChange = {},
        )
    }
}
