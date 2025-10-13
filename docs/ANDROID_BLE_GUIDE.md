# Android BLE 클라이언트 구현 가이드

## 📋 개요

이 문서는 M5Stack Core3 (ESP32-S3)의 BLE 서버와 통신하는 Android 앱을 개발하는 방법을 설명합니다.

## 🎯 목표

- BLE 장치 스캔
- M5Stack Core3와 연결
- Nordic UART Service (NUS)를 통한 메시지 송수신
- 연결 상태 관리

---

## 📱 Android 프로젝트 설정

### 1. build.gradle 의존성

```gradle
// app/build.gradle
android {
    compileSdk 34
    
    defaultConfig {
        minSdk 21  // BLE는 API 21 이상 필요
        targetSdk 34
    }
    
    buildFeatures {
        compose true
    }
}

dependencies {
    implementation 'androidx.core:core-ktx:1.12.0'
    implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.6.2'
    implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'
    
    // Compose (UI)
    implementation platform('androidx.compose:compose-bom:2023.10.01')
    implementation 'androidx.compose.ui:ui'
    implementation 'androidx.compose.material3:material3'
    implementation 'androidx.activity:activity-compose:1.8.0'
}
```

### 2. AndroidManifest.xml 권한

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Bluetooth 권한 -->
    <uses-permission android:name="android.permission.BLUETOOTH" />
    <uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
    
    <!-- Android 12 이상 필수 권한 -->
    <uses-permission android:name="android.permission.BLUETOOTH_SCAN"
        android:usesPermissionFlags="neverForLocation" />
    <uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
    
    <!-- 위치 권한 (BLE 스캔에 필요) -->
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    
    <!-- BLE 지원 필수 -->
    <uses-feature
        android:name="android.hardware.bluetooth_le"
        android:required="true" />

    <application
        android:name=".App"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:theme="@style/Theme.M5StackBLE">
        
        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

---

## 🔧 BLE 매니저 구현

### BLEManager.kt

```kotlin
package com.example.m5stackble

import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.*

/**
 * BLE 통신 매니저 클래스
 * M5Stack Core3 (ESP32-S3)와 BLE 통신을 관리합니다.
 */
class BLEManager(private val context: Context) {
    
    companion object {
        private const val TAG = "BLEManager"
        
        // Nordic UART Service UUID
        const val SERVICE_UUID = "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
        const val CHARACTERISTIC_UUID_RX = "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"  // 쓰기 (안드로이드 → ESP32)
        const val CHARACTERISTIC_UUID_TX = "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"  // 읽기 (ESP32 → 안드로이드)
        
        // M5Stack 장치 이름
        const val DEVICE_NAME = "M5Stack-Core3"
    }
    
    // Bluetooth 어댑터
    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothManager.adapter
    }
    
    // BLE Scanner
    private val bleScanner: BluetoothLeScanner? by lazy {
        bluetoothAdapter?.bluetoothLeScanner
    }
    
    // GATT 연결
    private var bluetoothGatt: BluetoothGatt? = null
    
    // Characteristics
    private var rxCharacteristic: BluetoothGattCharacteristic? = null
    private var txCharacteristic: BluetoothGattCharacteristic? = null
    
    // 상태 Flow
    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState
    
    private val _receivedMessages = MutableStateFlow<List<String>>(emptyList())
    val receivedMessages: StateFlow<List<String>> = _receivedMessages
    
    private val _scannedDevices = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val scannedDevices: StateFlow<List<BluetoothDevice>> = _scannedDevices
    
    /**
     * 연결 상태 enum
     */
    enum class ConnectionState {
        DISCONNECTED,
        SCANNING,
        CONNECTING,
        CONNECTED,
        ERROR
    }
    
    /**
     * BLE 스캔 콜백
     */
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            result?.device?.let { device ->
                if (device.name == DEVICE_NAME && !_scannedDevices.value.contains(device)) {
                    Log.d(TAG, "발견된 장치: ${device.name} (${device.address})")
                    _scannedDevices.value = _scannedDevices.value + device
                }
            }
        }
        
        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "스캔 실패: $errorCode")
            _connectionState.value = ConnectionState.ERROR
        }
    }
    
    /**
     * GATT 콜백
     */
    private val gattCallback = object : BluetoothGattCallback() {
        
        override fun onConnectionStateChange(gatt: BluetoothGatt?, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "GATT 연결됨")
                    _connectionState.value = ConnectionState.CONNECTING
                    
                    // 서비스 탐색 시작
                    gatt?.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "GATT 연결 해제됨")
                    _connectionState.value = ConnectionState.DISCONNECTED
                    cleanup()
                }
            }
        }
        
        override fun onServicesDiscovered(gatt: BluetoothGatt?, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "서비스 탐색 완료")
                
                // Nordic UART Service 찾기
                val service = gatt?.getService(UUID.fromString(SERVICE_UUID))
                if (service != null) {
                    rxCharacteristic = service.getCharacteristic(UUID.fromString(CHARACTERISTIC_UUID_RX))
                    txCharacteristic = service.getCharacteristic(UUID.fromString(CHARACTERISTIC_UUID_TX))
                    
                    // TX Characteristic에 대한 Notification 활성화
                    txCharacteristic?.let { char ->
                        gatt.setCharacteristicNotification(char, true)
                        
                        // Descriptor 설정
                        val descriptor = char.getDescriptor(
                            UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
                        )
                        descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        gatt.writeDescriptor(descriptor)
                    }
                    
                    _connectionState.value = ConnectionState.CONNECTED
                    Log.d(TAG, "✅ BLE 연결 완료!")
                } else {
                    Log.e(TAG, "Nordic UART Service를 찾을 수 없습니다")
                    _connectionState.value = ConnectionState.ERROR
                    gatt?.disconnect()
                }
            }
        }
        
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?
        ) {
            // ESP32에서 메시지 수신 (TX Characteristic)
            characteristic?.let {
                val message = String(it.value, Charsets.UTF_8).trim()
                Log.d(TAG, "✓ 수신: $message")
                _receivedMessages.value = _receivedMessages.value + message
            }
        }
        
        override fun onCharacteristicWrite(
            gatt: BluetoothGatt?,
            characteristic: BluetoothGattCharacteristic?,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "메시지 전송 성공")
            } else {
                Log.e(TAG, "메시지 전송 실패: $status")
            }
        }
    }
    
    /**
     * BLE 스캔 시작
     */
    fun startScan() {
        if (!checkBluetoothEnabled()) {
            Log.e(TAG, "Bluetooth가 비활성화되어 있습니다")
            return
        }
        
        _connectionState.value = ConnectionState.SCANNING
        _scannedDevices.value = emptyList()
        
        // 스캔 필터 (M5Stack 장치만 스캔)
        val scanFilter = ScanFilter.Builder()
            .setDeviceName(DEVICE_NAME)
            .build()
        
        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        
        try {
            bleScanner?.startScan(listOf(scanFilter), scanSettings, scanCallback)
            Log.d(TAG, "BLE 스캔 시작...")
        } catch (e: SecurityException) {
            Log.e(TAG, "권한 없음: ${e.message}")
            _connectionState.value = ConnectionState.ERROR
        }
    }
    
    /**
     * BLE 스캔 중지
     */
    fun stopScan() {
        try {
            bleScanner?.stopScan(scanCallback)
            Log.d(TAG, "BLE 스캔 중지")
            if (_connectionState.value == ConnectionState.SCANNING) {
                _connectionState.value = ConnectionState.DISCONNECTED
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "권한 없음: ${e.message}")
        }
    }
    
    /**
     * 장치에 연결
     */
    fun connect(device: BluetoothDevice) {
        stopScan()
        
        try {
            _connectionState.value = ConnectionState.CONNECTING
            bluetoothGatt = device.connectGatt(context, false, gattCallback)
            Log.d(TAG, "연결 시도: ${device.name} (${device.address})")
        } catch (e: SecurityException) {
            Log.e(TAG, "권한 없음: ${e.message}")
            _connectionState.value = ConnectionState.ERROR
        }
    }
    
    /**
     * 연결 해제
     */
    fun disconnect() {
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
            bluetoothGatt = null
            _connectionState.value = ConnectionState.DISCONNECTED
            Log.d(TAG, "연결 해제됨")
        } catch (e: SecurityException) {
            Log.e(TAG, "권한 없음: ${e.message}")
        }
    }
    
    /**
     * 메시지 전송 (핵심 기능!)
     */
    fun sendMessage(message: String): Boolean {
        val characteristic = rxCharacteristic
        val gatt = bluetoothGatt
        
        if (characteristic == null || gatt == null) {
            Log.e(TAG, "연결되지 않음")
            return false
        }
        
        if (_connectionState.value != ConnectionState.CONNECTED) {
            Log.e(TAG, "연결 상태가 아님")
            return false
        }
        
        try {
            // 메시지에 개행 문자 추가 (ESP32와 동일하게)
            val messageWithNewline = message + "\n"
            val data = messageWithNewline.toByteArray(Charsets.UTF_8)
            
            // BLE는 최대 512바이트까지 전송 가능
            if (data.size > 500) {
                Log.w(TAG, "메시지가 너무 큽니다: ${data.size} bytes")
                return false
            }
            
            characteristic.value = data
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            
            val success = gatt.writeCharacteristic(characteristic)
            
            if (success) {
                Log.d(TAG, "✓ 전송: $message")
            } else {
                Log.e(TAG, "전송 실패")
            }
            
            return success
        } catch (e: SecurityException) {
            Log.e(TAG, "권한 없음: ${e.message}")
            return false
        }
    }
    
    /**
     * Bluetooth 활성화 확인
     */
    private fun checkBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }
    
    /**
     * 리소스 정리
     */
    private fun cleanup() {
        rxCharacteristic = null
        txCharacteristic = null
    }
}
```

---

## 🎨 UI 구현 (Jetpack Compose)

### MainActivity.kt

```kotlin
package com.example.m5stackble

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    
    private lateinit var bleManager: BLEManager
    
    // 권한 요청 런처
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.entries.all { it.value }
        if (allGranted) {
            bleManager.startScan()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        bleManager = BLEManager(this)
        
        setContent {
            MaterialTheme {
                MainScreen(bleManager, ::requestPermissions)
            }
        }
    }
    
    private fun requestPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        
        val needsPermission = permissions.any {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        
        if (needsPermission) {
            requestPermissionLauncher.launch(permissions)
        } else {
            bleManager.startScan()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        bleManager.disconnect()
    }
}

@Composable
fun MainScreen(bleManager: BLEManager, requestPermissions: () -> Unit) {
    val connectionState by bleManager.connectionState.collectAsState()
    val scannedDevices by bleManager.scannedDevices.collectAsState()
    val receivedMessages by bleManager.receivedMessages.collectAsState()
    
    var inputText by remember { mutableStateOf("") }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("M5Stack BLE Assistant") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // 연결 상태
            ConnectionStatusCard(connectionState)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            when (connectionState) {
                BLEManager.ConnectionState.DISCONNECTED -> {
                    // 스캔 버튼
                    Button(
                        onClick = { requestPermissions() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("BLE 스캔 시작")
                    }
                }
                
                BLEManager.ConnectionState.SCANNING -> {
                    // 스캔 결과
                    Text("스캔 중...", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LazyColumn {
                        items(scannedDevices) { device ->
                            DeviceCard(device) {
                                bleManager.connect(device)
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { bleManager.stopScan() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("스캔 중지")
                    }
                }
                
                BLEManager.ConnectionState.CONNECTING -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text("연결 중...", modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                
                BLEManager.ConnectionState.CONNECTED -> {
                    // 메시지 입력
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("메시지") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Button(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                bleManager.sendMessage(inputText)
                                inputText = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("전송")
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 수신 메시지
                    Text("수신 메시지:", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    LazyColumn {
                        items(receivedMessages) { message ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = message,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { bleManager.disconnect() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("연결 해제")
                    }
                }
                
                BLEManager.ConnectionState.ERROR -> {
                    Text("오류 발생", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
fun ConnectionStatusCard(state: BLEManager.ConnectionState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (state) {
                BLEManager.ConnectionState.CONNECTED -> MaterialTheme.colorScheme.primaryContainer
                BLEManager.ConnectionState.ERROR -> MaterialTheme.colorScheme.errorContainer
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Text(
            text = "상태: ${state.name}",
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.titleMedium
        )
    }
}

@Composable
fun DeviceCard(device: BluetoothDevice, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = device.name ?: "Unknown", style = MaterialTheme.typography.titleMedium)
            Text(text = device.address, style = MaterialTheme.typography.bodySmall)
        }
    }
}
```

---

## 🧪 테스트 시나리오

### 1. 연결 테스트
1. M5Stack Core3에 펌웨어 업로드
2. Android 앱 실행
3. "BLE 스캔 시작" 버튼 클릭
4. "M5Stack-Core3" 장치 선택
5. 연결 확인

### 2. 메시지 전송 테스트
1. 연결 완료 후 메시지 입력
2. "전송" 버튼 클릭
3. ESP32 시리얼 모니터에서 메시지 확인

### 3. 메시지 수신 테스트
1. ESP32에서 LLM 응답 생성
2. Android 앱의 "수신 메시지" 영역에 표시 확인

---

## 🐛 트러블슈팅

### 문제 1: 장치가 스캔되지 않음
- **원인**: 권한 문제
- **해결**: 
  - 설정 → 앱 → 권한에서 위치, 블루투스 권한 확인
  - Android 12 이상: BLUETOOTH_SCAN, BLUETOOTH_CONNECT 권한 필요

### 문제 2: 연결 후 메시지 전송 안됨
- **원인**: Characteristic 찾기 실패
- **해결**:
  - UUID 확인 (대소문자 구분)
  - Service Discovery 완료 대기

### 문제 3: 메시지 수신 안됨
- **원인**: Notification 미활성화
- **해결**:
  - Descriptor 설정 확인
  - `setCharacteristicNotification(true)` 호출 확인

---

## 📚 참고 자료

- [Android BLE 공식 가이드](https://developer.android.com/guide/topics/connectivity/bluetooth-le)
- [Nordic UART Service 스펙](https://developer.nordicsemi.com/nRF_Connect_SDK/doc/latest/nrf/libraries/bluetooth_services/services/nus.html)
- [NimBLE-Arduino](https://github.com/h2zero/NimBLE-Arduino)

---

**작성일**: 2025-01-12  
**버전**: 1.0  
**작성자**: M5Stack LLM Project Team
