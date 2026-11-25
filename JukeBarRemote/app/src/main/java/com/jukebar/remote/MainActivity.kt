package com.jukebar.remote

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.jukebar.remote.bluetooth.ExplorerViewModel
import com.jukebar.remote.ui.ExplorerScreen
import com.jukebar.remote.ui.JukeBarTheme
import com.jukebar.remote.ui.RemoteScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val remoteVm: RemoteViewModel by viewModels()
    private val explorerVm: ExplorerViewModel by viewModels()

    private val connectPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { remoteVm.refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Keep volume / mute / playback / connection state in sync (also picks up hardware volume keys).
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    remoteVm.refresh()
                    delay(500)
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !remoteVm.hasConnectPermission()) {
            requestConnectPermission()
        }

        setContent {
            JukeBarTheme {
                AppRoot()
            }
        }
    }

    private fun requestConnectPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            connectPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }

    @Composable
    private fun AppRoot() {
        var explorerOpen by rememberSaveable { mutableStateOf(false) }
        val state by remoteVm.state.collectAsState()

        if (explorerOpen) {
            ExplorerScreen(vm = explorerVm, onBack = { explorerOpen = false })
        } else {
            RemoteScreen(
                state = state,
                onSetVolume = remoteVm::setVolume,
                onStep = remoteVm::step,
                onToggleMute = remoteVm::toggleMute,
                onMedia = remoteVm::media,
                onRequestPermission = ::requestConnectPermission,
                onOpenExplorer = { explorerOpen = true },
            )
        }
    }
}
