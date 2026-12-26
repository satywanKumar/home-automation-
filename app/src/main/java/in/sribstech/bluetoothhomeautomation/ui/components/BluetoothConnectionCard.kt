package `in`.sribstech.bluetoothhomeautomation.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BluetoothDisabled
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothConnectionState
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothDeviceModel
import `in`.sribstech.bluetoothhomeautomation.ui.theme.JetBrainsMonoFontFamily
import `in`.sribstech.bluetoothhomeautomation.ui.theme.LocalSbsColors

@Composable
fun BluetoothConnectionCard(
    connectionState: BluetoothConnectionState,
    lastSelectedDevice: BluetoothDeviceModel?,
    isBluetoothSupported: Boolean,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sbsColors = LocalSbsColors.current
    val activeDevice = connectionState.activeDevice

    val borderColor by animateColorAsState(
        targetValue = when (connectionState) {
            is BluetoothConnectionState.Connected -> sbsColors.connected.copy(alpha = 0.55f)
            is BluetoothConnectionState.Connecting -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
            is BluetoothConnectionState.Failed -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            BluetoothConnectionState.Disconnected -> sbsColors.cardBorder
        },
        animationSpec = tween(300),
        label = "bt_card_border"
    )

    val iconTint = when (connectionState) {
        is BluetoothConnectionState.Connected -> sbsColors.connected
        is BluetoothConnectionState.Connecting -> MaterialTheme.colorScheme.secondary
        is BluetoothConnectionState.Failed -> MaterialTheme.colorScheme.error
        BluetoothConnectionState.Disconnected -> MaterialTheme.colorScheme.primary
    }

    val iconContainer = when (connectionState) {
        is BluetoothConnectionState.Connected -> sbsColors.connectedContainer
        is BluetoothConnectionState.Connecting -> MaterialTheme.colorScheme.secondaryContainer
        is BluetoothConnectionState.Failed -> MaterialTheme.colorScheme.errorContainer
        BluetoothConnectionState.Disconnected -> MaterialTheme.colorScheme.primaryContainer
    }

    val btIcon = when (connectionState) {
        is BluetoothConnectionState.Connected -> Icons.Rounded.BluetoothConnected
        is BluetoothConnectionState.Connecting -> Icons.Rounded.BluetoothSearching
        is BluetoothConnectionState.Failed -> Icons.Outlined.BluetoothDisabled
        BluetoothConnectionState.Disconnected -> Icons.Rounded.Bluetooth
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            iconTint.copy(alpha = 0.08f),
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: Bluetooth glyph + label + live status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(iconContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (connectionState.isConnecting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = iconTint
                            )
                        } else {
                            Icon(
                                imageVector = btIcon,
                                contentDescription = "Bluetooth module icon",
                                tint = iconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "HC-05 MODULE LINK",
                            style = MaterialTheme.typography.labelSmall,
                            color = sbsColors.mutedText
                        )
                        Text(
                            text = when {
                                activeDevice != null -> activeDevice.displayName
                                !isBluetoothSupported -> "Bluetooth Unavailable"
                                else -> "No Device Selected"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Status pill & MAC address row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConnectionStatusIndicator(connectionState = connectionState)

                val macText = activeDevice?.address ?: "--:--:--:--:--:--"
                Text(
                    text = macText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (activeDevice != null) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        sbsColors.mutedText
                    },
                    maxLines = 1
                )
            }

            // Last paired hint (never auto-connects)
            if (connectionState is BluetoothConnectionState.Disconnected && lastSelectedDevice != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Last paired: ${lastSelectedDevice.displayName} (${lastSelectedDevice.address})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Error callout when connection fails
            AnimatedVisibility(
                visible = connectionState is BluetoothConnectionState.Failed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val errorMessage = (connectionState as? BluetoothConnectionState.Failed)?.message.orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Connection error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            // Primary action buttons: Connect / Retry / Disconnect (min 48.dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onConnectClick,
                    enabled = isBluetoothSupported && !connectionState.isConnecting,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("connect_bluetooth_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = sbsColors.disabledSurface,
                        disabledContentColor = sbsColors.disabledContent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bluetooth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            connectionState.isConnected -> "Switch Device"
                            connectionState.isConnecting -> "Connecting..."
                            else -> "Connect Bluetooth"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (connectionState is BluetoothConnectionState.Failed &&
                    (connectionState.device != null || lastSelectedDevice != null)
                ) {
                    OutlinedButton(
                        onClick = onRetryClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("retry_bluetooth_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onDisconnectClick,
                        enabled = connectionState.isConnected || connectionState.isConnecting,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("disconnect_bluetooth_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (connectionState.isConnected || connectionState.isConnecting) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                            } else {
                                sbsColors.cardBorder
                            }
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                            disabledContentColor = sbsColors.disabledContent
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Disconnect",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
