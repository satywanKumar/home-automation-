package `in`.sribstech.bluetoothhomeautomation.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.sribstech.bluetoothhomeautomation.R
import `in`.sribstech.bluetoothhomeautomation.model.RelayChannel
import `in`.sribstech.bluetoothhomeautomation.model.RelayItemState
import `in`.sribstech.bluetoothhomeautomation.ui.components.BluetoothConnectionCard
import `in`.sribstech.bluetoothhomeautomation.ui.components.RelayControlCard
import `in`.sribstech.bluetoothhomeautomation.ui.theme.JetBrainsMonoFontFamily
import `in`.sribstech.bluetoothhomeautomation.ui.theme.LocalSbsColors
import `in`.sribstech.bluetoothhomeautomation.viewmodel.HomeUiState

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRelayToggle: (RelayChannel, Boolean) -> Unit,
    onOpenActivityLog: () -> Unit,
    onCloseActivityLog: () -> Unit,
    onClearActivityLog: () -> Unit,
    onOpenSafetyDialog: () -> Unit,
    onCloseSafetyDialog: () -> Unit,
    onConfirmDisconnect: () -> Unit,
    onCancelDisconnect: () -> Unit,
    onConfirmMachineOn: () -> Unit,
    onCancelMachineOn: () -> Unit
) {
    val sbsColors = LocalSbsColors.current
    val isConnected = uiState.connectionState.isConnected

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Full-bleed edge-to-edge hero header
                item {
                    DashboardHeroHeader(
                        onOpenLog = onOpenActivityLog,
                        onOpenSafety = onOpenSafetyDialog
                    )
                }

                // Bluetooth Connection Card
                item {
                    BluetoothConnectionCard(
                        connectionState = uiState.connectionState,
                        lastSelectedDevice = uiState.lastSelectedDevice,
                        isBluetoothSupported = uiState.isBluetoothSupported,
                        onConnectClick = onConnectClick,
                        onDisconnectClick = onDisconnectClick,
                        onRetryClick = onRetryClick,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Compact SPP telemetry & Activity Log strip
                item {
                    TelemetryQuickBar(
                        commandsSentCount = uiState.commandsSentCount,
                        logCount = uiState.commandLogs.size,
                        onClick = onOpenActivityLog,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }

                // Section header for the 4 relay channels
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "4-CHANNEL RELAY BOARD",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (isConnected) {
                                    "Showing local command status until hardware ACK"
                                } else {
                                    "Controls locked until HC-05 connects"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = sbsColors.mutedText
                            )
                        }

                        Text(
                            text = if (isConnected) "ONLINE" else "LOCKED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isConnected) sbsColors.connected else sbsColors.warning,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isConnected) sbsColors.connectedContainer else sbsColors.warningContainer
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Responsive 1-column (phone) or 2-column (tablet/foldable) relay grid
                item {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        val useTwoColumns = maxWidth >= 520.dp
                        val channels = RelayChannel.entries

                        if (useTwoColumns) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                channels.chunked(2).forEach { rowChannels ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowChannels.forEach { channel ->
                                            val itemState = uiState.relayStates[channel]
                                                ?: RelayItemState(channel)
                                            RelayControlCard(
                                                itemState = itemState,
                                                isBluetoothConnected = isConnected,
                                                onTurnOn = { onRelayToggle(channel, true) },
                                                onTurnOff = { onRelayToggle(channel, false) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowChannels.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                channels.forEach { channel ->
                                    val itemState = uiState.relayStates[channel]
                                        ?: RelayItemState(channel)
                                    RelayControlCard(
                                        itemState = itemState,
                                        isBluetoothConnected = isConnected,
                                        onTurnOn = { onRelayToggle(channel, true) },
                                        onTurnOff = { onRelayToggle(channel, false) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Persistent electrical safety notice card
                item {
                    ElectricalSafetyCard(
                        onClick = onOpenSafetyDialog,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .navigationBarsPadding()
                    )
                }
            }
        }
    }

    // Dialogs & Sheets
    if (uiState.showDisconnectDialog) {
        DisconnectConfirmDialog(
            deviceName = uiState.connectionState.activeDevice?.displayName ?: "HC-05 module",
            onConfirm = onConfirmDisconnect,
            onDismiss = onCancelDisconnect
        )
    }

    if (uiState.showMachineConfirmDialog) {
        MachineActivationConfirmDialog(
            onConfirm = onConfirmMachineOn,
            onDismiss = onCancelMachineOn
        )
    }

    if (uiState.showSafetyDialog) {
        SafetyAndProtocolDialog(onDismiss = onCloseSafetyDialog)
    }

    if (uiState.showActivityLogSheet) {
        CommandActivityLogSheet(
            logs = uiState.commandLogs,
            onClear = onClearActivityLog,
            onDismiss = onCloseActivityLog
        )
    }
}

@Composable
private fun DashboardHeroHeader(
    onOpenLog: () -> Unit,
    onOpenSafety: () -> Unit
) {
    val heroPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798260432691)
    } else {
        null
    }
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.sbs_launcher_icon_1798260431534)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 148.dp)
    ) {
        AsyncImage(
            model = R.drawable.img_hero_banner_1798260432691,
            contentDescription = stringResource(R.string.cd_hero_banner),
            placeholder = heroPreview,
            error = heroPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
        )

        // Smooth scrim into obsidian dashboard surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                color = MaterialTheme.colorScheme.surface
            ) {
                AsyncImage(
                    model = R.drawable.sbs_launcher_icon_1798260431534,
                    contentDescription = stringResource(R.string.cd_app_logo),
                    placeholder = logoPreview,
                    error = logoPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.dashboard_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.dashboard_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenLog,
                    modifier = Modifier.testTag("open_activity_log_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = stringResource(R.string.cd_activity_log),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onOpenSafety,
                    modifier = Modifier.testTag("open_safety_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = stringResource(R.string.cd_safety_info),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryQuickBar(
    commandsSentCount: Int,
    logCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sbsColors = LocalSbsColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("serial_log_quick_bar")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, sbsColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "SPP UUID: 00001101-...-00805F9B34FB",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$commandsSentCount sent · $logCount log entries · Tap to inspect",
                    style = MaterialTheme.typography.bodySmall,
                    color = sbsColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open serial log",
                tint = sbsColors.mutedText,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ElectricalSafetyCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sbsColors = LocalSbsColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("electrical_safety_card")
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = sbsColors.warningContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, sbsColors.warning.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Electrical safety warning",
                tint = sbsColors.warning,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Electrical Safety Notice",
                    style = MaterialTheme.typography.titleSmall,
                    color = sbsColors.warning
                )
                Text(
                    text = "Relay and mains wiring must be installed by a qualified electrician. States reset to UNKNOWN on reconnect. Tap to view the 8 SPP commands.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
