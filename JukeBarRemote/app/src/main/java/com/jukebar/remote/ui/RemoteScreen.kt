package com.jukebar.remote.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jukebar.remote.RemoteState
import com.jukebar.remote.audio.MediaAction
import com.jukebar.remote.bluetooth.BtState
import com.jukebar.remote.bluetooth.BtStatus
import kotlin.math.roundToInt

@Composable
fun RemoteScreen(
    state: RemoteState,
    onSetVolume: (Int) -> Unit,
    onStep: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onMedia: (MediaAction) -> Unit,
    onRequestPermission: () -> Unit,
    onOpenExplorer: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(JukeColors.Bg)
            .systemBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Header(onOpenExplorer)
            StatusCard(state.bt)
            if (!state.bt.hasConnectPermission) PermissionCard(onRequestPermission)
            VolumeCard(state, onSetVolume, onStep, onToggleMute)
            TransportCard(state.playing, onMedia)
            UnavailableCard()
            Text(
                text = "Independent app, not affiliated with Zebronics. Only standard Bluetooth audio " +
                    "controls are used; nothing is sent to the soundbar that Android would not send " +
                    "to any Bluetooth speaker.",
                color = JukeColors.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun Header(onOpenExplorer: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "JUKE BAR REMOTE",
                color = JukeColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
            )
            Text(
                text = "ZEB-JUKE BAR 9400 PRO DOLBY",
                color = JukeColors.TextMuted,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
            )
        }
        CircleButton(
            icon = Icons.Rounded.Search,
            description = "Open Protocol Explorer",
            onClick = onOpenExplorer,
            size = 44.dp,
        )
    }
}

@Composable
private fun StatusCard(bt: BtStatus) {
    val context = LocalContext.current
    val color: Color
    val title: String
    val detail: String
    val icon: ImageVector
    when (bt.state) {
        BtState.Connected -> {
            color = JukeColors.Good
            title = bt.deviceName ?: "Bluetooth audio device"
            detail = if (bt.isJukeBar) {
                "Connected over Bluetooth audio (A2DP)"
            } else {
                "Connected, but this does not look like a Juke Bar"
            }
            icon = Icons.Rounded.BluetoothConnected
        }
        BtState.NoAudioDevice -> {
            color = JukeColors.Warn
            title = "Not connected"
            detail = "Pair and connect the soundbar in Android Bluetooth settings."
            icon = Icons.Rounded.Bluetooth
        }
        BtState.Off -> {
            color = JukeColors.Bad
            title = "Bluetooth is off"
            detail = "Turn Bluetooth on, then connect the soundbar."
            icon = Icons.Rounded.BluetoothDisabled
        }
        BtState.Unsupported -> {
            color = JukeColors.Bad
            title = "No Bluetooth"
            detail = "This device has no Bluetooth adapter."
            icon = Icons.Rounded.BluetoothDisabled
        }
    }

    RemoteCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                SectionLabel("BLUETOOTH")
                Text(
                    text = title,
                    color = JukeColors.TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(text = detail, color = JukeColors.TextMuted, fontSize = 12.sp)
            }
        }
        TextButton(
            onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
        ) {
            Text("Bluetooth settings", color = JukeColors.Accent)
        }
    }
}

@Composable
private fun PermissionCard(onRequestPermission: () -> Unit) {
    val context = LocalContext.current
    RemoteCard {
        SectionLabel("PERMISSION")
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Allow \"Nearby devices\" so the app can show your soundbar's name. Volume and " +
                "media controls work without it.",
            color = JukeColors.TextPrimary,
            fontSize = 13.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = JukeColors.Accent,
                    contentColor = JukeColors.OnAccent,
                ),
            ) { Text("Allow") }
            TextButton(
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            ) { Text("App settings", color = JukeColors.Accent) }
        }
    }
}

@Composable
private fun VolumeCard(
    state: RemoteState,
    onSetVolume: (Int) -> Unit,
    onStep: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
) {
    val max = state.maxVolume.coerceAtLeast(1)
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val shown = if (dragging) dragValue else state.volume.toFloat()
    val percent = (shown / max * 100f).roundToInt()

    RemoteCard {
        SectionLabel("MASTER VOLUME")
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = if (state.muted) "MUTED" else "$percent",
                color = if (state.muted) JukeColors.TextMuted else JukeColors.TextPrimary,
                fontSize = if (state.muted) 40.sp else 64.sp,
                fontWeight = FontWeight.Light,
            )
            if (!state.muted) {
                Text(
                    text = "%",
                    color = JukeColors.TextMuted,
                    fontSize = 22.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 12.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "level ${shown.roundToInt()} / $max",
                color = JukeColors.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        Slider(
            value = shown,
            onValueChange = {
                dragging = true
                dragValue = it
                onSetVolume(it.roundToInt())
            },
            onValueChangeFinished = { dragging = false },
            valueRange = 0f..max.toFloat(),
            steps = (max - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = JukeColors.Accent,
                activeTrackColor = JukeColors.Accent,
                inactiveTrackColor = JukeColors.SurfaceHigh,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleButton(
                icon = Icons.Rounded.Remove,
                description = "Volume down",
                onClick = { onStep(false) },
                size = 64.dp,
                repeatWhileHeld = true,
            )
            CircleButton(
                icon = if (state.muted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                description = if (state.muted) "Unmute" else "Mute",
                onClick = onToggleMute,
                size = 64.dp,
                container = if (state.muted) JukeColors.Accent else JukeColors.SurfaceHigh,
                pressedContainer = if (state.muted) JukeColors.AccentPressed else JukeColors.Outline,
                tint = if (state.muted) JukeColors.OnAccent else JukeColors.TextPrimary,
            )
            CircleButton(
                icon = Icons.Rounded.Add,
                description = "Volume up",
                onClick = { onStep(true) },
                size = 64.dp,
                repeatWhileHeld = true,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Sets the phone's media volume. The soundbar follows it only if it supports " +
                "Bluetooth absolute volume; otherwise the phone just lowers the signal level. " +
                "Mute silences what the phone sends.",
            color = JukeColors.TextMuted,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun TransportCard(playing: Boolean, onMedia: (MediaAction) -> Unit) {
    RemoteCard {
        SectionLabel("PLAYBACK")
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleButton(
                icon = Icons.Rounded.SkipPrevious,
                description = "Previous track",
                onClick = { onMedia(MediaAction.Previous) },
                size = 64.dp,
            )
            CircleButton(
                icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                description = if (playing) "Pause" else "Play",
                onClick = { onMedia(MediaAction.PlayPause) },
                size = 92.dp,
                container = JukeColors.Accent,
                pressedContainer = JukeColors.AccentPressed,
                tint = JukeColors.OnAccent,
            )
            CircleButton(
                icon = Icons.Rounded.SkipNext,
                description = "Next track",
                onClick = { onMedia(MediaAction.Next) },
                size = 64.dp,
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Sends standard media keys to whichever app is playing on your phone.",
            color = JukeColors.TextMuted,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun UnavailableCard() {
    RemoteCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("SOUNDBAR-ONLY CONTROLS", Modifier.weight(1f))
            Pill("UNAVAILABLE", JukeColors.Warn)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "The Juke Bar 9400 Pro comes with an IR remote and no companion app, and no " +
                "Bluetooth control protocol is published for it. These controls stay disabled " +
                "until a real, verified protocol is found. Use the search button at the top to " +
                "check your unit for BLE services.",
            color = JukeColors.TextMuted,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DisabledStepper("Bass")
            DisabledStepper("Treble")
            DisabledStepper("Satellite volume")
            DisabledAction("Sound mode / EQ", Icons.Rounded.GraphicEq)
            DisabledAction("Power", Icons.Rounded.PowerSettingsNew)
        }
    }
}

@Composable
private fun DisabledStepper(label: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JukeColors.TextMuted, fontSize = 15.sp, modifier = Modifier.weight(1f))
        CircleButton(
            icon = Icons.Rounded.Remove,
            description = "$label decrease (unavailable)",
            onClick = {},
            size = 40.dp,
            enabled = false,
        )
        Spacer(Modifier.width(10.dp))
        CircleButton(
            icon = Icons.Rounded.Add,
            description = "$label increase (unavailable)",
            onClick = {},
            size = 40.dp,
            enabled = false,
        )
    }
}

@Composable
private fun DisabledAction(label: String, icon: ImageVector) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = JukeColors.TextMuted, fontSize = 15.sp, modifier = Modifier.weight(1f))
        CircleButton(
            icon = icon,
            description = "$label (unavailable)",
            onClick = {},
            size = 40.dp,
            enabled = false,
        )
    }
}
