package com.jukebar.remote.bluetooth

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat

enum class BtState { Unsupported, Off, NoAudioDevice, Connected }

data class BtStatus(
    val state: BtState = BtState.NoAudioDevice,
    val deviceName: String? = null,
    val isJukeBar: Boolean = false,
    val hasConnectPermission: Boolean = true,
)

/**
 * Reports whether a Bluetooth A2DP audio output is connected, using public APIs only.
 * Detection works without the Nearby-devices permission; the permission only improves the
 * device name shown on Android 12+.
 */
class BluetoothMonitor(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    fun read(): BtStatus {
        val permission = hasConnectPermission()
        val bt = adapter ?: return BtStatus(BtState.Unsupported, hasConnectPermission = permission)
        if (!bt.isEnabled) return BtStatus(BtState.Off, hasConnectPermission = permission)

        val output = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
            ?: return BtStatus(BtState.NoAudioDevice, hasConnectPermission = permission)

        val name = output.productName?.toString()?.trim().orEmpty()
        return BtStatus(
            state = BtState.Connected,
            deviceName = name.ifBlank { null },
            isJukeBar = name.contains("juke", ignoreCase = true),
            hasConnectPermission = permission,
        )
    }
}
