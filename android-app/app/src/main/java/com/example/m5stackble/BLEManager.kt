package com.example.m5stackble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.content.Context
import android.util.Log
import java.util.*

/**
 * BLE 통신 매니저
 * M5Stack Core3 (ESP32-S3)와 Nordic UART Service (NUS)를 통해 통신합니다.
 */
class BLEManager(private val context: Context) {
    
    companion object {
        private const val TAG = "BLEManager"
        
        // Nordic UART Service (NUS) UUID
        val SERVICE_UUID: UUID = UUID.fromString("6E400001-B5A3-F393-E0A9-E50E24DCCA9E")
        
        // RX Characteristic (Android → M5Stack)
        val RX_CHAR_UUID: UUID = UUID.fromString("6E400002-B5A3-F393-E0A9-E50E24DCCA9E")
        
        // TX Characteristic (M5Stack → Android)
        val TX_CHAR_UUID: UUID = UUID.fromString("6E400003-B5A3-F393-E0A9-E50E24DCCA9E")
        
        // Client Characteristic Configuration Descriptor
        val CCCD_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        
        // M5Stack 장치 이름
        const val TARGET_DEVICE_NAME = "M5Stack-Core3"
    }
    
    // Bluetooth 어댑터
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothManager.adapter
    }
    
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null
    
    // Characteristics
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private var txCharacteristic: BluetoothGattCharacteristic? = null
    
    // 콜백
    var onDeviceFound: ((BluetoothDevice) -> Unit)? = null
    var onConnectionStateChanged: ((Boolean) -> Unit)? = null
    var onMessageReceived: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    
    /**
     * BLE 스캔 시작
     */
    @SuppressLint("MissingPermission")
    fun startScan() {
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
        
        if (bluetoothLeScanner == null) {
            onError?.invoke("Bluetooth LE not supported")
            return
        }
        
        Log.d(TAG, "Starting BLE scan...")
        bluetoothLeScanner?.startScan(scanCallback)
    }
    
    /**
     * BLE 스캔 중지
     */
    @SuppressLint("MissingPermission")
    fun stopScan() {
        bluetoothLeScanner?.stopScan(scanCallback)
        Log.d(TAG, "BLE scan stopped")
    }
    
    /**
     * 스캔 콜백
     */
    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val deviceName = device.name
            
            Log.d(TAG, "Device found: $deviceName (${device.address})")
            
            // M5Stack 장치인 경우에만 콜백 호출
            if (deviceName == TARGET_DEVICE_NAME) {
                Log.d(TAG, "Target device found: $deviceName")
                onDeviceFound?.invoke(device)
            }
        }
        
        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Scan failed with error: $errorCode")
            onError?.invoke("Scan failed: $errorCode")
        }
    }
    
    /**
     * 장치에 연결
     */
    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        Log.d(TAG, "Connecting to ${device.address}...")
        stopScan() // 스캔 중지
        
        bluetoothGatt = device.connectGatt(context, false, gattCallback)
    }
    
    /**
     * 연결 해제
     */
    @SuppressLint("MissingPermission")
    fun disconnect() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        rxCharacteristic = null
        txCharacteristic = null
        
        Log.d(TAG, "Disconnected")
    }
    
    /**
     * GATT 콜백
     */
    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected to GATT server")
                    onConnectionStateChanged?.invoke(true)
                    
                    // 서비스 탐색 시작
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected from GATT server")
                    onConnectionStateChanged?.invoke(false)
                }
            }
        }
        
        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Services discovered")
                
                // Nordic UART Service 찾기
                val service = gatt.getService(SERVICE_UUID)
                if (service != null) {
                    Log.d(TAG, "NUS service found")
                    
                    // RX Characteristic (쓰기용)
                    rxCharacteristic = service.getCharacteristic(RX_CHAR_UUID)
                    
                    // TX Characteristic (읽기/알림용)
                    txCharacteristic = service.getCharacteristic(TX_CHAR_UUID)
                    
                    // TX Characteristic에 대한 알림 활성화
                    if (txCharacteristic != null) {
                        gatt.setCharacteristicNotification(txCharacteristic, true)
                        
                        // CCCD 디스크립터 설정
                        val descriptor = txCharacteristic?.getDescriptor(CCCD_UUID)
                        descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                        
                        Log.d(TAG, "TX notifications enabled")
                    }
                } else {
                    Log.e(TAG, "NUS service not found")
                    onError?.invoke("NUS service not found")
                }
            } else {
                Log.e(TAG, "Service discovery failed: $status")
                onError?.invoke("Service discovery failed")
            }
        }
        
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            // TX Characteristic에서 데이터 수신
            if (characteristic.uuid == TX_CHAR_UUID) {
                val data = characteristic.value
                val message = String(data, Charsets.UTF_8)
                
                Log.d(TAG, "Received: $message")
                onMessageReceived?.invoke(message)
            }
        }
        
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Write successful")
            } else {
                Log.e(TAG, "Write failed: $status")
                onError?.invoke("Write failed")
            }
        }
    }
    
    /**
     * 메시지 전송
     * @param message 전송할 메시지
     */
    @SuppressLint("MissingPermission")
    fun sendMessage(message: String) {
        if (rxCharacteristic == null) {
            Log.e(TAG, "RX characteristic not available")
            onError?.invoke("Not connected")
            return
        }
        
        val data = message.toByteArray(Charsets.UTF_8)
        
        // MTU 크기 제한 (일반적으로 20바이트)
        val chunkSize = 20
        
        // 데이터를 청크로 나누어 전송
        for (i in data.indices step chunkSize) {
            val chunk = data.copyOfRange(i, minOf(i + chunkSize, data.size))
            
            rxCharacteristic?.value = chunk
            bluetoothGatt?.writeCharacteristic(rxCharacteristic)
            
            // 전송 간격 (충돌 방지)
            Thread.sleep(50)
        }
        
        Log.d(TAG, "Sent: $message (${data.size} bytes)")
    }
    
    /**
     * Bluetooth가 활성화되어 있는지 확인
     */
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }
}
