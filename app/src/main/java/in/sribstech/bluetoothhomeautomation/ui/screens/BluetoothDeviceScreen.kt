package `in`.sribstech.bluetoothhomeautomation.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import `in`.sribstech.bluetoothhomeautomation.R
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothDeviceModel
import `in`.sribstech.bluetoothhomeautomation.ui.theme.JetBrainsMonoFontFamily
import `in`.sribstech.bluetoothhomeautomation.ui.theme.LocalSbsColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BluetoothDeviceScreen(
    pairedDevices: List<BluetoothDeviceModel>,
    isLoading: Boolean,
    errorMessage: String?,
    activeConnectedMac: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onDeviceSelected: (BluetoothDeviceModel) -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val sbsColors = LocalSbsColors.current

    fun openBluetoothSettings() {
        val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Device may lack a Bluetooth settings screen.
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Paired Bluetooth Devices",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Classic SPP · HC-05 / HC-06",
                            style = MaterialTheme.typography.labelSmall,
                            color = sbsColors.mutedText
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("device_picker_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_paired_devices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh_devices),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Helpful pairing instruction banner (no scanning needed)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Only already-paired devices are shown. To add a new HC-05 module, pair it in Android Bluetooth Settings (default PIN: 1234 or 0000), then tap Refresh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Reading paired Bluetooth devices...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = sbsColors.mutedText
                                )
                            }
                        }
                    }

                    !errorMessage.isNullOrBlank() -> {
                        DeviceEmptyOrErrorState(
                            title = "Could Not Load Devices",
                            description = errorMessage,
                            isError = true,
                            primaryActionLabel = "Try Again",
                            onPrimaryAction = onRefresh,
                            onOpenSettings = ::openBluetoothSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    pairedDevices.isEmpty() -> {
                        DeviceEmptyOrErrorState(
                            title = "No Paired Devices Found",
                            description = "Pair your HC-05 Bluetooth module in Android Settings first, then return here and tap Refresh.",
                            isError = false,
                            primaryActionLabel = "Open Bluetooth Settings",
                            onPrimaryAction = ::openBluetoothSettings,
                            onOpenSettings = null,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PAIRED DEVICES (${pairedDevices.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = sbsColors.mutedText
                            )
                            OutlinedButton(
                                onClick = ::openBluetoothSettings,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("open_bt_settings_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, sbsColors.cardBorder),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "BT Settings",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("paired_devices_list"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(
                                items = pairedDevices,
                                key = { it.address }
                            ) { device ->
                                val isCurrentlyConnected = !activeConnectedMac.isNullOrBlank() &&
                                    device.address.equals(activeConnectedMac, ignoreCase = true)
                                PairedDeviceRow(
                                    device = device,
                                    isCurrentlyConnected = isCurrentlyConnected,
                                    onClick = { onDeviceSelected(device) }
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
private fun PairedDeviceRow(
    device: BluetoothDeviceModel,
    isCurrentlyConnected: Boolean,
    onClick: () -> Unit
) {
    val sbsColors = LocalSbsColors.current
    val borderColor = when {
        isCurrentlyConnected -> sbsColors.connected.copy(alpha = 0.7f)
        device.isLastUsed -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        else -> sbsColors.cardBorder
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("paired_device_item_${device.address.replace(":", "_")}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCurrentlyConnected -> sbsColors.connectedContainer
                            device.isLikelyHc05Module -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (device.isLikelyHc05Module) {
                        Icons.Rounded.Memory
                    } else {
                        Icons.Rounded.Bluetooth
                    },
                    contentDescription = "Paired Bluetooth device",
                    tint = when {
                        isCurrentlyConnected -> sbsColors.connected
                        device.isLikelyHc05Module -> MaterialTheme.colorScheme.secondary
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = device.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isCurrentlyConnected) {
                        DeviceTagPill(
                            text = "CONNECTED",
                            textColor = sbsColors.connected,
                            backgroundColor = sbsColors.connectedContainer
                        )
                    } else if (device.isLastUsed) {
                        DeviceTagPill(
                            text = "LAST USED",
                            textColor = MaterialTheme.colorScheme.secondary,
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    } else if (device.isLikelyHc05Module) {
                        DeviceTagPill(
                            text = "SPP",
                            textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                }

                Text(
                    text = device.address,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Normal
                    ),
                    color = sbsColors.mutedText
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Select device",
                tint = sbsColors.mutedText
            )
        }
    }
}

@Composable
private fun DeviceTagPill(
    text: String,
    textColor: androidx.compose.ui.graphics.Color,
    backgroundColor: androidx.compose.ui.graphics.Color
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = textColor,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        maxLines = 1
    )
}

@Composable
private fun DeviceEmptyOrErrorState(
    title: String,
    description: String,
    isError: Boolean,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val sbsColors = LocalSbsColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bt_empty_1798260431580)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isError) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Bluetooth error",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(36.dp)
                )
            }
        } else {
            AsyncImage(
                model = R.drawable.img_bt_empty_1798260431580,
                contentDescription = stringResource(R.string.cd_empty_bluetooth),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(164.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = sbsColors.mutedText,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onPrimaryAction,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("empty_state_primary_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = primaryActionLabel,
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (onOpenSettings != null) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("empty_state_settings_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, sbsColors.cardBorder)
            ) {
                Text(
                    text = "Open Bluetooth Settings",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
