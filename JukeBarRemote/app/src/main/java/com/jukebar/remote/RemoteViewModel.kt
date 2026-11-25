package com.jukebar.remote

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.jukebar.remote.audio.AudioController
import com.jukebar.remote.audio.MediaAction
import com.jukebar.remote.bluetooth.BluetoothMonitor
import com.jukebar.remote.bluetooth.BtStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RemoteState(
    val volume: Int = 0,
    val maxVolume: Int = 15,
    val muted: Boolean = false,
    val playing: Boolean = false,
    val bt: BtStatus = BtStatus(),
)

class RemoteViewModel(app: Application) : AndroidViewModel(app) {
    private val audio = AudioController(app)
    private val monitor = BluetoothMonitor(app)

    private val _state = MutableStateFlow(snapshot())
    val state: StateFlow<RemoteState> = _state.asStateFlow()

    private fun snapshot() = RemoteState(
        volume = audio.volume(),
        maxVolume = audio.maxVolume(),
        muted = audio.isMuted(),
        playing = audio.isPlaying(),
        bt = monitor.read(),
    )

    fun hasConnectPermission(): Boolean = monitor.hasConnectPermission()

    /** Cheap; called every ~500 ms while the app is visible so hardware volume keys stay in sync. */
    fun refresh() {
        _state.value = snapshot()
    }

    fun setVolume(level: Int) {
        if (audio.isMuted()) audio.setMuted(false)
        audio.setVolume(level)
        refresh()
    }

    fun step(up: Boolean) {
        audio.step(up)
        refresh()
    }

    fun toggleMute() {
        audio.setMuted(!audio.isMuted())
        refresh()
    }

    fun media(action: MediaAction) {
        audio.send(action)
        refresh()
    }
}
