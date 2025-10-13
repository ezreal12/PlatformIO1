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
    
    // 메시지 재조립을 위한 버퍼
    private val messageBuffer = StringBuilder()
    private var lastChunkTime = 0L
    private val CHUNK_TIMEOUT_MS = 1000L // 1초 타임아웃
    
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
        Log.d(TAG, "[TRACE] startScan() called")
        Log.d(TAG, "[TRACE] Getting BluetoothLeScanner from adapter")
        
        bluetoothLeScanner = bluetoothAdapter?.bluetoothLeScanner
        
        if (bluetoothLeScanner == null) {
            Log.e(TAG, "[ERROR] Bluetooth LE not supported - bluetoothLeScanner is null")
            Log.d(TAG, "[TRACE] bluetoothAdapter state: ${bluetoothAdapter?.state}")
            onError?.invoke("Bluetooth LE not supported")
            return
        }
        
        Log.d(TAG, "[SUCCESS] BluetoothLeScanner obtained successfully")
        Log.d(TAG, "[TRACE] Starting BLE scan with scanCallback")
        bluetoothLeScanner?.startScan(scanCallback)
        Log.d(TAG, "[SUCCESS] BLE scan started")
    }
    
    /**
     * BLE 스캔 중지
     */
    @SuppressLint("MissingPermission")
    fun stopScan() {
        Log.d(TAG, "[TRACE] stopScan() called")
        if (bluetoothLeScanner != null) {
            Log.d(TAG, "[TRACE] Stopping BLE scan")
            bluetoothLeScanner?.stopScan(scanCallback)
            Log.d(TAG, "[SUCCESS] BLE scan stopped")
        } else {
            Log.w(TAG, "[WARNING] stopScan() called but bluetoothLeScanner is null")
        }
    }
    
    /**
     * 스캔 콜백
     */
    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            Log.d(TAG, "[TRACE] onScanResult() called - callbackType: $callbackType")
            
            val device = result.device
            val deviceName = device.name
            val deviceAddress = device.address
            val rssi = result.rssi
            
            Log.d(TAG, "[SCAN] Device found: name='$deviceName', address='$deviceAddress', rssi=$rssi")
            Log.d(TAG, "[TRACE] Checking if device name matches target: '$deviceName' == '$TARGET_DEVICE_NAME'")
            
            // M5Stack 장치인 경우에만 콜백 호출
            if (deviceName == TARGET_DEVICE_NAME) {
                Log.d(TAG, "[SUCCESS] Target device found: $deviceName")
                Log.d(TAG, "[TRACE] Invoking onDeviceFound callback with device: $deviceAddress")
                onDeviceFound?.invoke(device)
            } else {
                Log.d(TAG, "[INFO] Non-target device ignored: '$deviceName'")
            }
        }
        
        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "[ERROR] Scan failed with error code: $errorCode")
            Log.d(TAG, "[TRACE] Error code meanings:")
            Log.d(TAG, "[TRACE] 1=SCAN_FAILED_ALREADY_STARTED, 2=SCAN_FAILED_APPLICATION_REGISTRATION_FAILED")
            Log.d(TAG, "[TRACE] 3=SCAN_FAILED_INTERNAL_ERROR, 4=SCAN_FAILED_FEATURE_UNSUPPORTED")
            Log.d(TAG, "[TRACE] 5=SCAN_FAILED_OUT_OF_HARDWARE_RESOURCES")
            onError?.invoke("Scan failed: $errorCode")
        }
    }
    
    /**
     * 장치에 연결
     */
    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice) {
        Log.d(TAG, "[TRACE] connect() called with device: ${device.address}")
        Log.d(TAG, "[TRACE] Device name: ${device.name}")
        Log.d(TAG, "[TRACE] Device bond state: ${device.bondState}")
        
        Log.d(TAG, "[TRACE] Stopping scan before connection")
        stopScan() // 스캔 중지
        
        Log.d(TAG, "[TRACE] Initiating GATT connection - autoConnect=false")
        bluetoothGatt = device.connectGatt(context, false, gattCallback)
        
        if (bluetoothGatt != null) {
            Log.d(TAG, "[SUCCESS] GATT connection initiated successfully")
        } else {
            Log.e(TAG, "[ERROR] Failed to initiate GATT connection - bluetoothGatt is null")
        }
    }
    
    /**
     * 연결 해제
     */
    @SuppressLint("MissingPermission")
    fun disconnect() {
        Log.d(TAG, "[TRACE] disconnect() called")
        
        if (bluetoothGatt != null) {
            Log.d(TAG, "[TRACE] Disconnecting GATT connection")
            bluetoothGatt?.disconnect()
            
            Log.d(TAG, "[TRACE] Closing GATT connection")
            bluetoothGatt?.close()
            
            Log.d(TAG, "[TRACE] Clearing GATT reference")
            bluetoothGatt = null
        } else {
            Log.w(TAG, "[WARNING] disconnect() called but bluetoothGatt is null")
        }
        
        Log.d(TAG, "[TRACE] Clearing characteristics")
        rxCharacteristic = null
        txCharacteristic = null
        
        Log.d(TAG, "[SUCCESS] Disconnection complete")
    }
    
    /**
     * GATT 콜백
     */
    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            Log.d(TAG, "[TRACE] onConnectionStateChange() - status: $status, newState: $newState")
            Log.d(TAG, "[TRACE] GATT device: ${gatt.device.address}")
            
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "[SUCCESS] Connected to GATT server")
                    Log.d(TAG, "[TRACE] Connection status code: $status (0=SUCCESS)")
                    Log.d(TAG, "[TRACE] Invoking onConnectionStateChanged(true)")
                    onConnectionStateChanged?.invoke(true)
                    
                    Log.d(TAG, "[TRACE] Starting service discovery")
                    val discoverResult = gatt.discoverServices()
                    Log.d(TAG, "[TRACE] discoverServices() returned: $discoverResult")
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "[INFO] Disconnected from GATT server")
                    Log.d(TAG, "[TRACE] Disconnection status code: $status")
                    Log.d(TAG, "[TRACE] Invoking onConnectionStateChanged(false)")
                    onConnectionStateChanged?.invoke(false)
                }
                BluetoothProfile.STATE_CONNECTING -> {
                    Log.d(TAG, "[INFO] Connecting to GATT server...")
                }
                BluetoothProfile.STATE_DISCONNECTING -> {
                    Log.d(TAG, "[INFO] Disconnecting from GATT server...")
                }
                else -> {
                    Log.w(TAG, "[WARNING] Unknown connection state: $newState")
                }
            }
        }
        
        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            Log.d(TAG, "[TRACE] onServicesDiscovered() - status: $status")
            
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "[SUCCESS] Services discovered successfully")
                
                // 모든 서비스 로깅
                Log.d(TAG, "[TRACE] Available services count: ${gatt.services.size}")
                gatt.services.forEach { service ->
                    Log.d(TAG, "[TRACE] Service UUID: ${service.uuid}")
                }
                
                // Nordic UART Service 찾기
                Log.d(TAG, "[TRACE] Looking for NUS service: $SERVICE_UUID")
                val service = gatt.getService(SERVICE_UUID)
                
                if (service != null) {
                    Log.d(TAG, "[SUCCESS] NUS service found")
                    Log.d(TAG, "[TRACE] Service characteristics count: ${service.characteristics.size}")
                    
                    // 모든 Characteristic 로깅
                    service.characteristics.forEach { char ->
                        Log.d(TAG, "[TRACE] Characteristic UUID: ${char.uuid}, Properties: ${char.properties}")
                    }
                    
                    // RX Characteristic (쓰기용)
                    Log.d(TAG, "[TRACE] Getting RX characteristic: $RX_CHAR_UUID")
                    rxCharacteristic = service.getCharacteristic(RX_CHAR_UUID)
                    if (rxCharacteristic != null) {
                        Log.d(TAG, "[SUCCESS] RX characteristic found - Properties: ${rxCharacteristic!!.properties}")
                    } else {
                        Log.e(TAG, "[ERROR] RX characteristic not found")
                    }
                    
                    // TX Characteristic (읽기/알림용)
                    Log.d(TAG, "[TRACE] Getting TX characteristic: $TX_CHAR_UUID")
                    txCharacteristic = service.getCharacteristic(TX_CHAR_UUID)
                    
                    if (txCharacteristic != null) {
                        Log.d(TAG, "[SUCCESS] TX characteristic found - Properties: ${txCharacteristic!!.properties}")
                        
                        Log.d(TAG, "[TRACE] Enabling notifications for TX characteristic")
                        val notifyResult = gatt.setCharacteristicNotification(txCharacteristic, true)
                        Log.d(TAG, "[TRACE] setCharacteristicNotification result: $notifyResult")
                        
                        // CCCD 디스크립터 설정
                        Log.d(TAG, "[TRACE] Getting CCCD descriptor: $CCCD_UUID")
                        val descriptor = txCharacteristic?.getDescriptor(CCCD_UUID)
                        
                        if (descriptor != null) {
                            Log.d(TAG, "[SUCCESS] CCCD descriptor found")
                            Log.d(TAG, "[TRACE] Setting descriptor value to ENABLE_NOTIFICATION_VALUE")
                            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                            
                            Log.d(TAG, "[TRACE] Writing descriptor")
                            val writeResult = gatt.writeDescriptor(descriptor)
                            Log.d(TAG, "[TRACE] writeDescriptor result: $writeResult")
                        } else {
                            Log.e(TAG, "[ERROR] CCCD descriptor not found")
                        }
                        
                        Log.d(TAG, "[SUCCESS] TX notifications setup complete")
                    } else {
                        Log.e(TAG, "[ERROR] TX characteristic not found")
                    }
                } else {
                    Log.e(TAG, "[ERROR] NUS service not found")
                    Log.d(TAG, "[TRACE] Expected service UUID: $SERVICE_UUID")
                    onError?.invoke("NUS service not found")
                }
            } else {
                Log.e(TAG, "[ERROR] Service discovery failed with status: $status")
                Log.d(TAG, "[TRACE] GATT status codes: 0=SUCCESS, 133=GATT_ERROR, 8=GATT_INSUFFICIENT_AUTHENTICATION")
                onError?.invoke("Service discovery failed")
            }
        }
        
        @Deprecated("Deprecated in Java")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            Log.d(TAG, "[TRACE] onCharacteristicChanged() called")
            Log.d(TAG, "[TRACE] Characteristic UUID: ${characteristic.uuid}")
            Log.d(TAG, "[TRACE] Expected TX UUID: $TX_CHAR_UUID")
            
            // TX Characteristic에서 데이터 수신
            if (characteristic.uuid == TX_CHAR_UUID) {
                Log.d(TAG, "[SUCCESS] Data received from TX characteristic")
                
                val data = characteristic.value
                Log.d(TAG, "[TRACE] Raw data length: ${data?.size ?: 0} bytes")
                
                if (data != null && data.isNotEmpty()) {
                    // 원시 바이트 데이터 로깅 (16진수)
                    val hexString = data.joinToString(" ") { "%02x".format(it) }
                    Log.d(TAG, "[TRACE] Raw bytes (hex): $hexString")
                    
                    // 바이트 데이터 로깅 (10진수)
                    val decString = data.joinToString(" ") { it.toString() }
                    Log.d(TAG, "[TRACE] Raw bytes (dec): $decString")
                    
                    // UTF-8 디코딩
                    val chunk = String(data, Charsets.UTF_8)
                    Log.d(TAG, "[DATA] Received chunk (UTF-8): '$chunk'")
                    Log.d(TAG, "[TRACE] Chunk length: ${chunk.length} characters")
                    
                    // 청크 재조립 로직
                    processMessageChunk(chunk)
                } else {
                    Log.w(TAG, "[WARNING] Received empty or null data")
                }
            } else {
                Log.w(TAG, "[WARNING] Data received from unexpected characteristic: ${characteristic.uuid}")
            }
        }
        
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            Log.d(TAG, "[TRACE] onCharacteristicWrite() - status: $status")
            Log.d(TAG, "[TRACE] Characteristic UUID: ${characteristic.uuid}")
            Log.d(TAG, "[TRACE] Written data size: ${characteristic.value?.size ?: 0} bytes")
            
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "[SUCCESS] Characteristic write successful")
            } else {
                Log.e(TAG, "[ERROR] Characteristic write failed with status: $status")
                Log.d(TAG, "[TRACE] GATT write status codes: 0=SUCCESS, 1=GATT_READ_NOT_PERMITTED, 3=GATT_WRITE_NOT_PERMITTED")
                Log.d(TAG, "[TRACE] 5=GATT_INSUFFICIENT_AUTHENTICATION, 15=GATT_INSUFFICIENT_ENCRYPTION")
                onError?.invoke("Write failed")
            }
        }
        
        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            Log.d(TAG, "[TRACE] onDescriptorWrite() - status: $status")
            Log.d(TAG, "[TRACE] Descriptor UUID: ${descriptor.uuid}")
            
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "[SUCCESS] Descriptor write successful")
                if (descriptor.uuid == CCCD_UUID) {
                    Log.d(TAG, "[SUCCESS] CCCD descriptor configured - notifications should now work")
                }
            } else {
                Log.e(TAG, "[ERROR] Descriptor write failed with status: $status")
            }
        }
    }
    
    /**
     * 메시지 전송
     * @param message 전송할 메시지
     */
    @SuppressLint("MissingPermission")
    fun sendMessage(message: String) {
        Log.d(TAG, "[TRACE] sendMessage() called with message: '$message'")
        Log.d(TAG, "[TRACE] Message length: ${message.length} characters")
        
        if (rxCharacteristic == null) {
            Log.e(TAG, "[ERROR] RX characteristic not available - cannot send message")
            Log.d(TAG, "[TRACE] Connection state - bluetoothGatt: ${bluetoothGatt != null}")
            Log.d(TAG, "[TRACE] Connection state - rxCharacteristic: ${rxCharacteristic != null}")
            Log.d(TAG, "[TRACE] Connection state - txCharacteristic: ${txCharacteristic != null}")
            onError?.invoke("Not connected")
            return
        }
        
        Log.d(TAG, "[SUCCESS] RX characteristic available")
        
        val data = message.toByteArray(Charsets.UTF_8)
        Log.d(TAG, "[TRACE] Message converted to UTF-8 bytes: ${data.size} bytes")
        
        // 원시 바이트 데이터 로깅
        val hexString = data.joinToString(" ") { "%02x".format(it) }
        Log.d(TAG, "[TRACE] Bytes to send (hex): $hexString")
        
        // MTU 크기 제한 (일반적으로 20바이트)
        val chunkSize = 20
        val totalChunks = (data.size + chunkSize - 1) / chunkSize
        Log.d(TAG, "[TRACE] Splitting into $totalChunks chunks of max $chunkSize bytes")
        
        // 데이터를 청크로 나누어 전송
        for (i in data.indices step chunkSize) {
            val chunkStart = i
            val chunkEnd = minOf(i + chunkSize, data.size)
            val chunk = data.copyOfRange(chunkStart, chunkEnd)
            val chunkNumber = (i / chunkSize) + 1
            
            Log.d(TAG, "[TRACE] Sending chunk $chunkNumber/$totalChunks (bytes $chunkStart-${chunkEnd-1}): ${chunk.size} bytes")
            
            val chunkHex = chunk.joinToString(" ") { "%02x".format(it) }
            Log.d(TAG, "[TRACE] Chunk $chunkNumber data (hex): $chunkHex")
            
            rxCharacteristic?.value = chunk
            val writeResult = bluetoothGatt?.writeCharacteristic(rxCharacteristic)
            Log.d(TAG, "[TRACE] writeCharacteristic() for chunk $chunkNumber returned: $writeResult")
            
            // 전송 간격 (충돌 방지)
            if (i + chunkSize < data.size) {
                Log.d(TAG, "[TRACE] Waiting 50ms before next chunk")
                Thread.sleep(50)
            }
        }
        
        Log.d(TAG, "[SUCCESS] Message send initiated: '$message' (${data.size} bytes total)")
    }
    
    /**
     * Bluetooth가 활성화되어 있는지 확인
     */
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }
    
    /**
     * 메시지 청크 재조립 처리
     */
    private fun processMessageChunk(chunk: String) {
        val currentTime = System.currentTimeMillis()
        
        Log.d(TAG, "[CHUNK] Processing chunk: '$chunk'")
        Log.d(TAG, "[CHUNK] Current buffer: '${messageBuffer.toString()}'")
        
        // 이전 청크와의 시간 간격이 타임아웃을 초과하면 버퍼 초기화
        if (currentTime - lastChunkTime > CHUNK_TIMEOUT_MS && messageBuffer.isNotEmpty()) {
            Log.w(TAG, "[CHUNK] Timeout exceeded, flushing incomplete buffer: '${messageBuffer.toString()}'")
            val incompleteMessage = messageBuffer.toString()
            messageBuffer.clear()
            
            // 불완전한 메시지도 전달 (디버깅용)
            if (incompleteMessage.isNotBlank()) {
                Log.d(TAG, "[CHUNK] Invoking callback for incomplete message")
                onMessageReceived?.invoke(incompleteMessage)
            }
        }
        
        // 청크를 버퍼에 추가
        messageBuffer.append(chunk)
        lastChunkTime = currentTime
        
        Log.d(TAG, "[CHUNK] Updated buffer: '${messageBuffer.toString()}'")
        Log.d(TAG, "[CHUNK] Buffer length: ${messageBuffer.length}")
        
        // 메시지가 완료되었는지 확인 (개행 문자로 종료)
        val completeMessage = messageBuffer.toString()
        if (completeMessage.endsWith('\n')) {
            Log.d(TAG, "[CHUNK] Complete message detected (ends with newline)")
            
            // 완성된 메시지 추출 (개행 문자 제거)
            val finalMessage = completeMessage.trimEnd('\n')
            messageBuffer.clear()
            
            Log.d(TAG, "[CHUNK] Final assembled message: '$finalMessage'")
            Log.d(TAG, "[CHUNK] Final message length: ${finalMessage.length}")
            
            // 빈 메시지가 아닌 경우만 전달
            if (finalMessage.isNotBlank()) {
                // 제어 문자 확인
                val hasControlChars = finalMessage.any { it.isISOControl() }
                if (hasControlChars) {
                    Log.w(TAG, "[WARNING] Final message contains control characters")
                    finalMessage.forEachIndexed { index, char ->
                        if (char.isISOControl()) {
                            Log.d(TAG, "[TRACE] Control char at position $index: code=${char.code}")
                        }
                    }
                }
                
                Log.d(TAG, "[CHUNK] Invoking callback for complete message")
                onMessageReceived?.invoke(finalMessage)
            } else {
                Log.w(TAG, "[WARNING] Final message is blank after cleanup")
            }
        } else {
            Log.d(TAG, "[CHUNK] Message incomplete, waiting for more chunks...")
        }
    }
}
