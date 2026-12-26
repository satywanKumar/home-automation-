package `in`.sribstech.bluetoothhomeautomation.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.sribstech.bluetoothhomeautomation.model.CommandLogEntry
import `in`.sribstech.bluetoothhomeautomation.model.LogDirection
import `in`.sribstech.bluetoothhomeautomation.model.RelayCommands
import `in`.sribstech.bluetoothhomeautomation.ui.theme.JetBrainsMonoFontFamily
import `in`.sribstech.bluetoothhomeautomation.ui.theme.LocalSbsColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DisconnectConfirmDialog(
    deviceName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Outlined.LinkOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = "Disconnect Bluetooth?",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = "Closing the connection to $deviceName will disable all relay controls and reset local status indicators to UNKNOWN. Connected appliances will remain in their physical relay state.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_disconnect_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Disconnect")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_disconnect_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun MachineActivationConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val sbsColors = LocalSbsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = sbsColors.warning
            )
        },
        title = {
            Text(
                text = "Activate Machine (CH 04)?",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = "This will send MACHINE_ON\\n to Channel 4. Confirm the connected machine is safe to energize and clear of obstructions before continuing.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_machine_on_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = sbsColors.warning,
                    contentColor = MaterialTheme.colorScheme.background
                )
            ) {
                Text(
                    text = "Send MACHINE_ON",
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cancel_machine_on_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SafetyAndProtocolDialog(
    onDismiss: () -> Unit
) {
    val sbsColors = LocalSbsColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = sbsColors.warning
            )
        },
        title = {
            Text(
                text = "Safety & Command Protocol",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = sbsColors.warningContainer,
                    border = BorderStroke(1.dp, sbsColors.warning.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "Mains AC relay wiring must be installed and inspected by a qualified electrician. This app never auto-starts appliances and marks states as UNKNOWN after reconnect until confirmed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = sbsColors.warning,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Text(
                    text = "SPP COMMANDS (UTF-8 + \\n)",
                    style = MaterialTheme.typography.labelSmall,
                    color = sbsColors.mutedText
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RelayCommands.allPairs().forEach { (name, onCmd, offCmd) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$onCmd / $offCmd",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_safety_dialog_button")
            ) {
                Text("Got It")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandActivityLogSheet(
    logs: List<CommandLogEntry>,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sbsColors = LocalSbsColors.current
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = "Serial Activity Log",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "TX commands, RX Arduino ACK & socket events",
                            style = MaterialTheme.typography.bodySmall,
                            color = sbsColors.mutedText
                        )
                    }
                }

                TextButton(
                    onClick = onClear,
                    enabled = logs.isNotEmpty(),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("clear_activity_log_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(4.dp))
                    Text("Clear")
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = sbsColors.cardBorder)
            Spacer(Modifier.height(10.dp))

            if (logs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No serial events recorded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = sbsColors.mutedText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .testTag("activity_log_list"),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(items = logs, key = { it.id }) { entry ->
                        val (dirLabel, dirColor, dirBg) = when (entry.direction) {
                            LogDirection.TX -> Triple(
                                "TX",
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.secondaryContainer
                            )
                            LogDirection.RX -> Triple(
                                "RX",
                                sbsColors.connected,
                                sbsColors.connectedContainer
                            )
                            LogDirection.STATUS -> Triple(
                                "SYS",
                                MaterialTheme.colorScheme.onPrimaryContainer,
                                MaterialTheme.colorScheme.primaryContainer
                            )
                            LogDirection.ERROR -> Triple(
                                "ERR",
                                MaterialTheme.colorScheme.error,
                                MaterialTheme.colorScheme.errorContainer
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = timeFormat.format(Date(entry.timestampMillis)),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = sbsColors.mutedText
                            )
                            Text(
                                text = dirLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = dirColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(dirBg)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = if (entry.direction == LogDirection.TX ||
                                        entry.direction == LogDirection.RX
                                    ) {
                                        JetBrainsMonoFontFamily
                                    } else {
                                        MaterialTheme.typography.bodySmall.fontFamily
                                    }
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
