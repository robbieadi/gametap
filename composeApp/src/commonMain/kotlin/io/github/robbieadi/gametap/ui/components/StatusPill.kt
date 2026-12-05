package io.github.robbieadi.gametap.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.robbieadi.gametap.platform.TransportState
import io.github.robbieadi.gametap.ui.theme.GamepadColors

fun TransportState.label(): String = when (this) {
    TransportState.Unsupported -> "Not supported on this device"
    TransportState.Idle -> "Not connected"
    TransportState.Advertising -> "Waiting for a host"
    is TransportState.Connected -> "Connected to $hostName"
    is TransportState.Error -> message
}

private fun TransportState.color(): Color = when (this) {
    is TransportState.Connected -> GamepadColors.Connected
    TransportState.Advertising -> GamepadColors.Warning
    TransportState.Idle -> GamepadColors.Label
    TransportState.Unsupported, is TransportState.Error -> GamepadColors.Error
}

/** With [onClick], the pill is the gamepad's menu button: larger, and outlined like the controls. */
@Composable
fun StatusPill(state: TransportState, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(GamepadColors.Surface, shape)
            .then(
                if (onClick != null) {
                    // The same 1.5 px outline the gamepad canvas draws around its controls.
                    Modifier
                        .border(with(LocalDensity.current) { 1.5f.toDp() }, GamepadColors.Outline, shape)
                        .clickable(onClickLabel = "Open menu", onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(
                horizontal = if (onClick !=
                    null
                ) {
                    18.dp
                } else {
                    12.dp
                },
                vertical = if (onClick != null) 10.dp else 5.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).background(state.color(), CircleShape))
        Text(
            text = state.label(),
            style = MaterialTheme.typography.labelMedium,
            color = GamepadColors.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
