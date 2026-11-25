package com.jukebar.remote.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jukebar.remote.bluetooth.BleDevice
import com.jukebar.remote.bluetooth.ExplorerViewModel

@Composable
fun ExplorerScreen(vm: ExplorerViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val needed: Array<String> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    fun allGranted(): Boolean = needed.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    var pendingInspect by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        if (result.values.all { it }) {
            val address = pendingInspect
            if (address != null) vm.inspect(address) else vm.startScan()
        } else {
            vm.note("Permission denied. Scanning and inspecting need Bluetooth (Nearby devices) access.")
        }
        pendingInspect = null
    }

    BackHandler(onBack = onBack)

    val sorted = state.devices.sortedWith(
        compareByDescending<BleDevice> { it.bonded }.thenByDescending { it.rssi ?: Int.MIN_VALUE },
    )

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    description = "Back",
                    onClick = onBack,
                    size = 44.dp,
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "PROTOCOL EXPLORER",
                    color = JukeColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
            }

            RemoteCard {
                SectionLabel("WHAT THIS DOES")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Finds out whether the soundbar exposes a Bluetooth Low Energy (GATT) " +
                        "interface. It scans, lists your paired devices, and can connect to read the " +
                        "list of services. It is strictly read-only: nothing is ever written to the " +
                        "soundbar. Most soundbars are classic-Bluetooth only and will show no GATT " +
                        "services; that is a valid result. Put the soundbar in Bluetooth mode first.",
                    color = JukeColors.TextMuted,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (state.scanning) {
                                vm.stopScan()
                            } else if (allGranted()) {
                                vm.startScan()
                            } else {
                                pendingInspect = null
                                launcher.launch(needed)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JukeColors.Accent,
                            contentColor = JukeColors.OnAccent,
                        ),
                    ) { Text(if (state.scanning) "Stop scan" else "Scan") }
                    TextButton(onClick = { vm.clearLog() }) {
                        Text("Clear log", color = JukeColors.Accent)
                    }
                }
            }

            RemoteCard {
                SectionLabel("DEVICES")
                Spacer(Modifier.height(8.dp))
                if (sorted.isEmpty()) {
                    Text(
                        text = "None yet. Tap Scan. Tap a device to read its GATT services.",
                        color = JukeColors.TextMuted,
                        fontSize = 12.sp,
                    )
                }
                sorted.forEach { device ->
                    DeviceRow(device, enabled = !state.inspecting) {
                        if (allGranted()) {
                            vm.inspect(device.address)
                        } else {
                            pendingInspect = device.address
                            launcher.launch(needed)
                        }
                    }
                }
            }

            RemoteCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("LOG", Modifier.weight(1f))
                    if (state.inspecting) Pill("WORKING", JukeColors.Warn)
                    TextButton(
                        onClick = { clipboard.setText(AnnotatedString(state.log.joinToString("\n"))) },
                        enabled = state.log.isNotEmpty(),
                    ) { Text("Copy", color = JukeColors.Accent) }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.log.isEmpty()) "Nothing yet." else state.log.joinToString("\n"),
                    color = JukeColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun DeviceRow(device: BleDevice, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .border(1.dp, JukeColors.Outline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = device.name ?: "Unknown device",
                color = if (enabled) JukeColors.TextPrimary else JukeColors.TextMuted,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = device.address + (device.rssi?.let { "   $it dBm" } ?: ""),
                color = JukeColors.TextMuted,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
        if (device.bonded) Pill("PAIRED", JukeColors.Good)
    }
}
