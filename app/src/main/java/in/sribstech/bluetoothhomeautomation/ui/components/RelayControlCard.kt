package `in`.sribstech.bluetoothhomeautomation.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Fluorescent
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import `in`.sribstech.bluetoothhomeautomation.model.RelayChannel
import `in`.sribstech.bluetoothhomeautomation.model.RelayItemState
import `in`.sribstech.bluetoothhomeautomation.model.RelayStatus
import `in`.sribstech.bluetoothhomeautomation.ui.theme.JetBrainsMonoFontFamily
import `in`.sribstech.bluetoothhomeautomation.ui.theme.LocalSbsColors

@Composable
fun RelayControlCard(
    itemState: RelayItemState,
    isBluetoothConnected: Boolean,
    onTurnOn: () -> Unit,
    onTurnOff: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sbsColors = LocalSbsColors.current
    val channel = itemState.channel
    val status = itemState.status
    val controlsEnabled = isBluetoothConnected && !itemState.isSending

    val isOnVisual = status.isActiveVisual
    val isOffVisual = status == RelayStatus.OFF_COMMAND_SENT || status == RelayStatus.OFF_CONFIRMED

    val statusColor = when (status) {
        RelayStatus.UNKNOWN -> sbsColors.unknown
        RelayStatus.ON_COMMAND_SENT -> MaterialTheme.colorScheme.secondary
        RelayStatus.ON_CONFIRMED -> sbsColors.connected
        RelayStatus.OFF_COMMAND_SENT -> sbsColors.warning
        RelayStatus.OFF_CONFIRMED -> sbsColors.mutedText
    }

    val statusContainer = when (status) {
        RelayStatus.UNKNOWN -> sbsColors.unknownContainer
        RelayStatus.ON_COMMAND_SENT -> MaterialTheme.colorScheme.secondaryContainer
        RelayStatus.ON_CONFIRMED -> sbsColors.connectedContainer
        RelayStatus.OFF_COMMAND_SENT -> sbsColors.warningContainer
        RelayStatus.OFF_CONFIRMED -> sbsColors.unknownContainer
    }

    val borderColor by animateColorAsState(
        targetValue = when {
            !isBluetoothConnected -> sbsColors.cardBorder.copy(alpha = 0.65f)
            status == RelayStatus.ON_CONFIRMED -> sbsColors.connected.copy(alpha = 0.65f)
            status == RelayStatus.ON_COMMAND_SENT -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
            else -> sbsColors.cardBorderActive
        },
        animationSpec = tween(250),
        label = "relay_border"
    )

    val iconTint by animateColorAsState(
        targetValue = when {
            !isBluetoothConnected -> sbsColors.disabledContent
            isOnVisual -> statusColor
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(250),
        label = "relay_icon_tint"
    )

    val fanTransition = rememberInfiniteTransition(label = "fan_spin")
    val fanRotation by fanTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fan_angle"
    )
    val shouldSpin = isBluetoothConnected && isOnVisual &&
        (channel == RelayChannel.FAN || channel == RelayChannel.MACHINE)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("relay_card_ch_${channel.channelNumber}")
            .alpha(if (isBluetoothConnected) 1f else 0.72f),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (isOnVisual && isBluetoothConnected) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isOnVisual && isBluetoothConnected) {
                                statusColor.copy(alpha = 0.11f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top metadata row: channel badge + status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CH 0${channel.channelNumber}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.primaryContainer
                            .let { MaterialTheme.colorScheme.onPrimaryContainer },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )

                    if (channel.requiresOnConfirmation) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(sbsColors.warningContainer)
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = sbsColors.warning,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "SAFETY",
                                style = MaterialTheme.typography.labelSmall,
                                color = sbsColors.warning
                            )
                        }
                    }
                }

                // Status badge clearly separates UNKNOWN vs Command Sent vs Hardware Confirmed
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(statusContainer)
                        .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .semantics {
                            contentDescription = "${channel.deviceName} status: ${status.displayLabel}"
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = status.shortBadge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = statusColor,
                        maxLines = 1
                    )
                }
            }

            // Icon + Device title + current descriptive state
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isOnVisual && isBluetoothConnected) {
                                statusContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isOnVisual && isBluetoothConnected) {
                                statusColor.copy(alpha = 0.4f)
                            } else {
                                sbsColors.cardBorder
                            },
                            shape = RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = relayIconFor(channel, isOnVisual),
                        contentDescription = "${channel.deviceName} icon",
                        tint = iconTint,
                        modifier = Modifier
                            .size(26.dp)
                            .rotate(if (shouldSpin) fanRotation else 0f)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = channel.deviceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isBluetoothConnected) {
                            status.displayLabel
                        } else {
                            "Connect Bluetooth to enable control"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isBluetoothConnected) statusColor else sbsColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Explicit ON / OFF command buttons (min height 48.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTurnOn,
                    enabled = controlsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("relay_on_ch_${channel.channelNumber}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOnVisual) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isOnVisual) {
                            MaterialTheme.colorScheme.onSecondary
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        },
                        disabledContainerColor = sbsColors.disabledSurface,
                        disabledContentColor = sbsColors.disabledContent
                    )
                ) {
                    if (itemState.isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PowerSettingsNew,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "ON",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onTurnOff,
                    enabled = controlsEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("relay_off_ch_${channel.channelNumber}"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            !controlsEnabled -> sbsColors.cardBorder
                            isOffVisual -> sbsColors.warning
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (isOffVisual && controlsEnabled) {
                            sbsColors.warningContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        contentColor = if (isOffVisual) {
                            sbsColors.warning
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        disabledContentColor = sbsColors.disabledContent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "OFF",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun relayIconFor(channel: RelayChannel, isOnVisual: Boolean): ImageVector {
    return when (channel) {
        RelayChannel.LED_BULB -> if (isOnVisual) Icons.Rounded.Lightbulb else Icons.Outlined.Lightbulb
        RelayChannel.FAN -> Icons.Rounded.Air
        RelayChannel.TUBE_LIGHT -> Icons.Rounded.Fluorescent
        RelayChannel.MACHINE -> Icons.Rounded.Settings
    }
}
