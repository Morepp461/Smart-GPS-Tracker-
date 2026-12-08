package com.example.wearable

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class BleDeviceItem(
    val id: String,
    val displayName: String,
    val rssi: Int,
    internal val device: BluetoothDevice
)

enum class BleConnectionStatus {
    DISCONNECTED, SCANNING, CONNECTING, DISCOVERING, CONNECTED, UNSUPPORTED, ERROR
}

/**
 * Cross-vendor BLE adapter for standard Bluetooth SIG GATT services only.
 * It deliberately does not issue proprietary commands to smartwatch firmware.
 */
class BleHeartRateMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val adapter: BluetoothAdapter? get() = manager.adapter

    private val _devices = MutableStateFlow<List<BleDeviceItem>>(emptyList())
    val devices: StateFlow<List<BleDeviceItem>> = _devices.asStateFlow()

    private val _status = MutableStateFlow(BleConnectionStatus.DISCONNECTED)
    val status: StateFlow<BleConnectionStatus> = _status.asStateFlow()

    private val _connectedName = MutableStateFlow<String?>(null)
    val connectedName: StateFlow<String?> = _connectedName.asStateFlow()

    private val _heartRateBpm = MutableStateFlow<Int?>(null)
    val heartRateBpm: StateFlow<Int?> = _heartRateBpm.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var scanning = false
    private var gatt: BluetoothGatt? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device ?: return
            val id = runCatching { device.address }.getOrNull() ?: return
            val name = runCatching { device.name }.getOrNull()
                ?: result.scanRecord?.deviceName
                ?: "Bluetooth device"
            val item = BleDeviceItem(id, name, result.rssi, device)
            _devices.value = (_devices.value.filterNot { it.id == id } + item)
                .sortedByDescending { it.rssi }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            _status.value = BleConnectionStatus.ERROR
            _message.value = "Bluetooth scan failed (code $errorCode)."
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _status.value = BleConnectionStatus.ERROR
                _message.value = "Bluetooth GATT connection failed (code $status)."
                closeGatt()
                return
            }
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    _status.value = BleConnectionStatus.DISCOVERING
                    runCatching { gatt.discoverServices() }
                        .onFailure {
                            _status.value = BleConnectionStatus.ERROR
                            _message.value = it.message
                        }
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    _status.value = BleConnectionStatus.DISCONNECTED
                    _connectedName.value = null
                    _heartRateBpm.value = null
                    closeGatt()
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                _status.value = BleConnectionStatus.ERROR
                _message.value = "Could not inspect the wearable's Bluetooth services."
                return
            }
            val service = gatt.getService(StandardBleProfiles.HEART_RATE_SERVICE)
            val characteristic = service?.getCharacteristic(StandardBleProfiles.HEART_RATE_MEASUREMENT)
            if (characteristic == null) {
                _status.value = BleConnectionStatus.UNSUPPORTED
                _message.value = "Connected, but this device does not expose the standard Heart Rate Service."
                return
            }
            val enabled = runCatching { gatt.setCharacteristicNotification(characteristic, true) }.getOrDefault(false)
            val descriptor = characteristic.getDescriptor(CLIENT_CONFIGURATION_UUID)
            if (!enabled || descriptor == null) {
                _status.value = BleConnectionStatus.ERROR
                _message.value = "The wearable does not allow heart-rate notifications."
                return
            }
            val writeResult = if (Build.VERSION.SDK_INT >= 33) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                if (gatt.writeDescriptor(descriptor)) BluetoothGatt.GATT_SUCCESS else BluetoothGatt.GATT_FAILURE
            }
            if (writeResult != BluetoothGatt.GATT_SUCCESS) {
                _status.value = BleConnectionStatus.ERROR
                _message.value = "Could not enable heart-rate notifications."
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (descriptor.uuid == CLIENT_CONFIGURATION_UUID && status == BluetoothGatt.GATT_SUCCESS) {
                _status.value = BleConnectionStatus.CONNECTED
                _message.value = "Live heart-rate data connected through standard BLE GATT."
            } else if (status != BluetoothGatt.GATT_SUCCESS) {
                _status.value = BleConnectionStatus.ERROR
                _message.value = "Heart-rate subscription failed (code $status)."
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val value = characteristic.value ?: return
            publishHeartRate(value)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            publishHeartRate(value)
        }
    }

    fun startScan(): Boolean {
        if (!hasPermission(Manifest.permission.BLUETOOTH_SCAN) && Build.VERSION.SDK_INT >= 31) {
            _message.value = "Bluetooth scan permission is required."
            return false
        }
        val scanner = adapter?.bluetoothLeScanner
        if (scanner == null) {
            _status.value = BleConnectionStatus.ERROR
            _message.value = "Bluetooth LE is unavailable or disabled."
            return false
        }
        _devices.value = emptyList()
        return runCatching {
            scanner.startScan(scanCallback)
            scanning = true
            _status.value = BleConnectionStatus.SCANNING
            _message.value = "Scanning nearby Bluetooth LE devices."
            true
        }.getOrElse {
            _status.value = BleConnectionStatus.ERROR
            _message.value = it.message
            false
        }
    }

    fun stopScan() {
        if (!scanning) return
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
        scanning = false
        if (_status.value == BleConnectionStatus.SCANNING) _status.value = BleConnectionStatus.DISCONNECTED
    }

    fun connect(item: BleDeviceItem): Boolean {
        if (Build.VERSION.SDK_INT >= 31 && !hasPermission(Manifest.permission.BLUETOOTH_CONNECT)) {
            _message.value = "Bluetooth connect permission is required."
            return false
        }
        stopScan()
        closeGatt()
        _status.value = BleConnectionStatus.CONNECTING
        _connectedName.value = item.displayName
        return runCatching {
            gatt = if (Build.VERSION.SDK_INT >= 23) {
                item.device.connectGatt(appContext, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            } else {
                item.device.connectGatt(appContext, false, gattCallback)
            }
            gatt != null
        }.getOrElse {
            _status.value = BleConnectionStatus.ERROR
            _message.value = it.message
            false
        }
    }

    fun disconnect() {
        stopScan()
        runCatching { gatt?.disconnect() }
        closeGatt()
        _status.value = BleConnectionStatus.DISCONNECTED
        _connectedName.value = null
        _heartRateBpm.value = null
    }

    fun close() = disconnect()

    private fun publishHeartRate(value: ByteArray) {
        if (value.size < 2) return
        val flags = value[0].toInt() and 0xFF
        val bpm = if ((flags and 0x01) != 0 && value.size >= 3) {
            (value[1].toInt() and 0xFF) or ((value[2].toInt() and 0xFF) shl 8)
        } else {
            value[1].toInt() and 0xFF
        }
        if (bpm in 25..240) _heartRateBpm.value = bpm
    }

    private fun closeGatt() {
        runCatching { gatt?.close() }
        gatt = null
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        private val CLIENT_CONFIGURATION_UUID: UUID =
            UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
