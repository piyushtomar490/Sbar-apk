package com.jukebar.remote.bluetooth

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class BleDevice(
    val address: String,
    val name: String?,
    val rssi: Int?,
    val bonded: Boolean,
)

data class ExplorerState(
    val scanning: Boolean = false,
    val inspecting: Boolean = false,
    val devices: List<BleDevice> = emptyList(),
    val log: List<String> = emptyList(),
)

/**
 * Read-only investigation tool. It scans for BLE advertisers, lists paired devices, and can open a
 * GATT connection to list a device's services and characteristics. It NEVER writes to any
 * characteristic, so it cannot change the soundbar's state. Whatever it finds is shown verbatim;
 * nothing is interpreted or guessed.
 */
class ExplorerViewModel(app: Application) : AndroidViewModel(app) {
    private val context: Context = app.applicationContext
    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private val _state = MutableStateFlow(ExplorerState())
    val state: StateFlow<ExplorerState> = _state.asStateFlow()

    private var scanJob: Job? = null
    private var gattJob: Job? = null
    private var scanCallback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null

    fun note(line: String) {
        _state.update { it.copy(log = (it.log + line).takeLast(400)) }
    }

    fun clearLog() {
        _state.update { it.copy(log = emptyList()) }
    }

    @SuppressLint("MissingPermission")
    private fun bondedDevices(): List<BleDevice> = try {
        adapter?.bondedDevices.orEmpty().map { BleDevice(it.address, it.name, null, true) }
    } catch (_: SecurityException) {
        emptyList()
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        val bt = adapter
        if (bt == null || !bt.isEnabled) {
            note("Bluetooth is off or unavailable.")
            return
        }
        val scanner = bt.bluetoothLeScanner
        if (scanner == null) {
            note("BLE scanner unavailable.")
            return
        }
        stopScan()
        _state.update { it.copy(scanning = true, devices = bondedDevices()) }
        note("Scanning for BLE advertisers for 10 s. Paired devices are listed as 'paired'.")

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                addResult(result)
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>) {
                results.forEach { addResult(it) }
            }

            override fun onScanFailed(errorCode: Int) {
                note("Scan failed (error $errorCode). On Android 11 and below, Location must be switched on.")
                _state.update { it.copy(scanning = false) }
            }
        }
        scanCallback = callback
        try {
            scanner.startScan(callback)
        } catch (_: SecurityException) {
            note("Missing Bluetooth permission.")
            scanCallback = null
            _state.update { it.copy(scanning = false) }
            return
        }
        scanJob = viewModelScope.launch {
            delay(10_000)
            stopScanner()
            note("Scan finished.")
        }
    }

    @SuppressLint("MissingPermission")
    private fun addResult(result: ScanResult) {
        val address = result.device.address
        val name = result.scanRecord?.deviceName ?: try {
            result.device.name
        } catch (_: SecurityException) {
            null
        }
        _state.update { s ->
            val existing = s.devices.firstOrNull { it.address == address }
            val updated = BleDevice(address, name ?: existing?.name, result.rssi, existing?.bonded ?: false)
            s.copy(
                devices = if (existing == null) {
                    s.devices + updated
                } else {
                    s.devices.map { if (it.address == address) updated else it }
                },
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanner() {
        try {
            scanCallback?.let { adapter?.bluetoothLeScanner?.stopScan(it) }
        } catch (_: SecurityException) {
        } catch (_: IllegalStateException) {
        }
        scanCallback = null
        _state.update { it.copy(scanning = false) }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        stopScanner()
    }

    @SuppressLint("MissingPermission")
    fun inspect(address: String) {
        if (_state.value.inspecting) {
            note("Already inspecting a device.")
            return
        }
        val bt = adapter ?: return
        stopScan()
        val device = try {
            bt.getRemoteDevice(address)
        } catch (_: IllegalArgumentException) {
            note("Invalid address: $address")
            return
        }
        _state.update { it.copy(inspecting = true) }
        note("Connecting over BLE (GATT) to $address. Read-only: services are listed, nothing is written.")
        try {
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } catch (_: SecurityException) {
            note("Missing Bluetooth permission.")
            _state.update { it.copy(inspecting = false) }
            return
        }
        gattJob = viewModelScope.launch {
            delay(15_000)
            note("Timed out. Many classic-Bluetooth-only soundbars do not accept BLE GATT connections.")
            closeGatt()
        }
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        gattJob?.cancel()
        gattJob = null
        try {
            gatt?.disconnect()
            gatt?.close()
        } catch (_: SecurityException) {
        }
        gatt = null
        _state.update { it.copy(inspecting = false) }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when {
                newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS -> {
                    note("Connected. Discovering services...")
                    try {
                        g.discoverServices()
                    } catch (_: SecurityException) {
                        closeGatt()
                    }
                }
                newState == BluetoothProfile.STATE_DISCONNECTED -> {
                    note(
                        if (status == BluetoothGatt.GATT_SUCCESS) {
                            "Disconnected."
                        } else {
                            "Disconnected (GATT status $status). The device did not accept a BLE connection."
                        },
                    )
                    closeGatt()
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                note("Service discovery failed (status $status).")
                closeGatt()
                return
            }
            val services = g.services.orEmpty()
            if (services.isEmpty()) {
                note("The device exposes no GATT services.")
            } else {
                note("${services.size} GATT service(s) found:")
                services.forEach { service ->
                    note("- Service ${describeUuid(service.uuid)}")
                    service.characteristics.forEach { c ->
                        note("    Characteristic ${describeUuid(c.uuid)}  [${describeProps(c.properties)}]")
                    }
                }
            }
            closeGatt()
        }
    }

    private fun describeUuid(uuid: UUID): String {
        val s = uuid.toString().lowercase()
        val baseSuffix = "-0000-1000-8000-00805f9b34fb"
        if (s.startsWith("0000") && s.endsWith(baseSuffix)) {
            val short = s.substring(4, 8)
            val label = when (short) {
                "1800" -> "Generic Access"
                "1801" -> "Generic Attribute"
                "180a" -> "Device Information"
                "180f" -> "Battery"
                else -> null
            }
            return "0x${short.uppercase()}" + (label?.let { " ($it)" } ?: "")
        }
        return "$s (vendor-specific)"
    }

    private fun describeProps(p: Int): String {
        val parts = buildList {
            if ((p and BluetoothGattCharacteristic.PROPERTY_READ) != 0) add("read")
            if ((p and BluetoothGattCharacteristic.PROPERTY_WRITE) != 0) add("write")
            if ((p and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0) add("write-no-response")
            if ((p and BluetoothGattCharacteristic.PROPERTY_NOTIFY) != 0) add("notify")
            if ((p and BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0) add("indicate")
        }
        return parts.joinToString(", ").ifEmpty { "none" }
    }

    override fun onCleared() {
        stopScan()
        closeGatt()
    }
}
