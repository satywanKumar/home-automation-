package `in`.sribstech.bluetoothhomeautomation.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.sribstech.bluetoothhomeautomation.model.BluetoothConnectionState
import `in`.sribstech.bluetoothhomeautomation.ui.theme.LocalSbsColors

@Composable
fun ConnectionStatusIndicator(
    connectionState: BluetoothConnectionState,
    modifier: Modifier = Modifier
) {
    val sbsColors = LocalSbsColors.current

    val (label, accentColor, containerColor) = when (connectionState) {
        is BluetoothConnectionState.Connected -> Triple(
            "Connected",
            sbsColors.connected,
            sbsColors.connectedContainer
        )

        is BluetoothConnectionState.Connecting -> Triple(
            "Connecting",
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.secondaryContainer
        )

        is BluetoothConnectionState.Failed -> Triple(
            "Connection Failed",
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.errorContainer
        )

        BluetoothConnectionState.Disconnected -> Triple(
            "Disconnected",
            sbsColors.unknown,
            sbsColors.unknownContainer
        )
    }

    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(260),
        label = "status_accent"
    )
    val animatedContainer by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(260),
        label = "status_container"
    )

    val shouldPulse = connectionState.isConnecting || connectionState.isConnected
    val infiniteTransition = rememberInfiniteTransition(label = "status_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (shouldPulse) 1.9f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (connectionState.isConnecting) 750 else 1600,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = if (shouldPulse) 0.65f else 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (connectionState.isConnecting) 750 else 1600,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = modifier
            .testTag("connection_status_badge")
            .semantics { contentDescription = "Bluetooth connection status: $label" }
            .clip(RoundedCornerShape(50))
            .background(animatedContainer)
            .border(
                width = 1.dp,
                color = animatedAccent.copy(alpha = 0.4f),
                shape = RoundedCornerShape(50)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(14.dp)
        ) {
            if (shouldPulse) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(pulseScale)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(animatedAccent)
                )
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(animatedAccent)
            )
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = animatedAccent,
            maxLines = 1
        )
    }
}
