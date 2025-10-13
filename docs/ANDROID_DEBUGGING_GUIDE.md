# Android BLE 앱 디버깅 가이드

## 📱 개요

본 문서는 M5Stack Core3와 통신하는 Android BLE 앱의 디버깅, 로깅, 성능 분석 및 문제 해결 방법을 제공합니다. 개발자가 일반적인 문제를 식별하고 해결하는 데 도움이 되는 도구와 기법을 설명합니다.

## 🔍 디버깅 도구 및 환경

### 1. ADB (Android Debug Bridge) 

#### 기본 명령어
```bash
# 연결된 장치 확인
adb devices

# 앱 설치
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 앱 삭제
adb uninstall com.example.m5stackble

# 앱 시작
adb shell am start -n com.example.m5stackble/.MainActivity

# 앱 강제 종료
adb shell am force-stop com.example.m5stackble

# 파일/이미지 전송 (PC → 장치)
adb push file.txt /sdcard/

# 파일 가져오기 (장치 → PC)
adb pull /sdcard/logfile.txt ./
```

#### 여러 장치 처리
```bash
# 특정 장치 지정
adb -s R3CY208ZAMV install app-debug.apk

# 무선 디버깅 연결
adb connect 192.168.1.100:5555
```

### 2. Logcat을 통한 로그 분석

#### 실시간 로그 모니터링
```bash
# 모든 로그 보기
adb logcat

# 앱별 로그 필터링
adb logcat --pid=$(adb shell pidof com.example.m5stackble)

# 태그별 필터링
adb logcat BLEManager:D *:S

# 정규식 필터링
adb logcat | grep -E "(M5Stack|BLE|com.example.m5stackble)"

# 시간 포함 로그
adb logcat -v time | grep "BLEManager"

# 로그 저장
adb logcat > app_log.txt
```

#### 로그 레벨 설명
```
V: Verbose (가장 낮은 우선순위)
D: Debug (개발 중 디버깅 정보)
I: Info (일반적인 정보)
W: Warning (경고, 잠재적 문제)
E: Error (오류, 문제 발생)
F: Fatal (심각한 오류, 앱 충돌)
```

### 3. 그래픽 도구

#### Android Studio 디버거
- **Break Points**: 중단점 설정 및 조건부 중단점 사용
- **Variables**: 변수 상태 모니터링
- **Evaluate Expression**: 런타임 표현식 평가
- **Debugger Tabs**: Frames, Threads, Variables, Watches 활용

#### Layout Inspector
Android Studio의 Layout Inspector를 통한 UI 디버깅:
1. Run → Debug 'app'으로 앱 실행
2. Tools → Layout Inspector 선택
3. 실행 중인 프로세스 선택
4. UI 요소 검사 및 계층 구조 확인

## 📊 성능 분석

### 1. 시스템 성능 모니터링

#### CPU 및 메모리 사용량
```bash
# 메모리 사용량 확인
adb shell dumpsys meminfo com.example.m5stackble

# CPU 사용량
adb shell top -m 10 | grep m5stackble
```

#### 배터리 사용량 확인
```bash
# 배터리 통계 확인
adb shell dumpsys batterystats com.example.m5stackble

# 배터리 통계 초기화
adb shell dumpsys batterystats --reset
```

### 2. BLE 특화 디버깅

#### BLE 연결 상태 확인
```bash
# Bluetooth 상태 확인
adb shell dumpsys bluetooth_manager

# BLE 스캔 결과 확인
adb shell btsnoop
```

#### 성능 측정
```bash
# 연결 시간 및 처리량 측정 코드
long startTime = System.currentTimeMillis();
// BLE 작업 실행
long endTime = System.currentTimeMillis();
Log.d("BLEPerformance", "Operation took " + (endTime - startTime) + "ms");
```

### 3. Android Profiler 활용

#### 메모리 프로파일링
1. Android Studio에서 Run → Profile 'app' 선택
2. Memory Profiler 선택
3. 힙 덤프 캡처 (Capture Heap Dump) 수행
4. 메모리 누수 및 과도한 할당 확인

#### CPU 프로파일링
1. CPU Profiler 선택
2. Record 버튼 클릭
3. 앱 작업 수행
4. Stop 버튼 클릭
5. 호출 트리 분석

## 🐛 일반적인 문제 해결

### 1. BLE 연결 문제

#### 스캔 실패
```
문제: 장치가 스캔되지 않음
원인: 
- 위치 권한 거부
- 위치 서비스 꺼짐 (API 23+)
- Bluetooth 꺼짐

해결:
- AndroidManifest.xml에서 필요한 권한 확인
  - BLUETOOTH_SCAN, BLUETOOTH_CONNECT (API 31+)
  - ACCESS_FINE_LOCATION
- 위치 서비스 활성화
- 블루투스 활성화
```

#### 연결 실패
```
문제: 장치 스캔은 되나 연결 실패
원인:
- 권한 문제
- M5Stack과 거리가 멀음
- M5Stack의 BLE 서비스 문제

해결:
- BLUETOOTH_CONNECT 권한 확인
- 장치 근접성 확인
- M5Stack 재부팅
- BLE 서비스 UUID 확인
```

### 2. 데이터 통신 문제

#### 데이터 전송 실패
```
문제: BLE 데이터 송신 실패
원인:
- MTU 크기 초과
- Characteristic 속성 문제
- 연결 불안정

해결:
- MTU 크기 확인 및 대용량 데이터 분할 전송
- Characteristic의 쓰기 권한 확인
- 연결 상태 모니터링 및 재연결 로직 구현
```

#### 데이터 수신 문제
```
문제: BLE 알림/데이터 수신 안됨
원인:
- Notification 미활성화
- CCCD 설정 오류
- Descriptor 쓰기 실패

해결:
- setCharacteristicNotification(true) 확인
- CCCD UUID 확인 (00002902-0000-1000-8000-00805f9b34fb)
- BluetoothGattCallback 재확인
```

### 3. 앱 성능 문제

#### UI 응답성 저하
```
문제: UI 지연 또는 프리징
원인:
- 메인 스레드에서 BLE 작업 수행
- 과도한 로깅
- 대용량 데이터 처리

해결:
- BLE 작업을 백그라운드 스레드로 이동
- 로그 레벨 최적화
- 데이터 처리 최적화 및 배치 처리
```

#### 배터리 소모 문제
```
문제: 과도한 배터리 소모
원인:
- 지속적인 BLE 스캔
- 짧은 연결 간격
- 백그라운드에서 과도한 처리

해결:
- 스캔 간격 및 시간 제한 설정
- 연결 파라미터 최적화
- 백그라운드 작업 최소화
```

## 📝 코드 예제

### 1. 디버그 로깅 개선
```kotlin
object BLELogger {
    private const val TAG = "BLEManager"
    
    // 로그 레벨
    enum class LogLevel { VERBOSE, DEBUG, INFO, WARNING, ERROR }
    
    // 현재 로그 레벨 (빌드 타입에 따라 조정)
    var currentLogLevel = if (BuildConfig.DEBUG) LogLevel.VERBOSE else LogLevel.WARNING
    
    // 로그 기록 활성화 여부
    var isLoggingEnabled = BuildConfig.DEBUG
    
    // 로그 파일
    private var logFile: File? = null
    
    fun v(message: String) = log(LogLevel.VERBOSE, message)
    fun d(message: String) = log(LogLevel.DEBUG, message)
    fun i(message: String) = log(LogLevel.INFO, message)
    fun w(message: String) = log(LogLevel.WARNING, message)
    fun e(message: String, throwable: Throwable? = null) = log(LogLevel.ERROR, message, throwable)
    
    private fun log(level: LogLevel, message: String, throwable: Throwable? = null) {
        if (!isLoggingEnabled || level.ordinal < currentLogLevel.ordinal) return
        
        when (level) {
            LogLevel.VERBOSE -> Log.v(TAG, message)
            LogLevel.DEBUG -> Log.d(TAG, message)
            LogLevel.INFO -> Log.i(TAG, message)
            LogLevel.WARNING -> Log.w(TAG, message)
            LogLevel.ERROR -> throwable?.let { Log.e(TAG, message, it) } ?: Log.e(TAG, message)
        }
        
        // 파일에 로그 기록 (옵션)
        logToFile("${level.name}: $message")
    }
    
    private fun logToFile(message: String) {
        // 파일 로깅 구현 (필요시)
    }
}

// 사용 예
BLELogger.d("BLE 연결 시도: ${device.address}")
```

### 2. 디버그 빌드 조건부 코드
```kotlin
class BLEManager(private val context: Context) {
    
    // 디버그 모드 여부
    private val isDebugMode = BuildConfig.DEBUG
    
    // 연결 시도
    fun connect(device: BluetoothDevice) {
        if (isDebugMode) {
            // 상세 로그 및 타이밍
            val startTime = System.currentTimeMillis()
            Log.d(TAG, "연결 시작: ${device.address} - ${device.name}")
            
            // 연결 타임아웃 증가
            bluetoothGatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE, BluetoothDevice.PHY_LE_1M_MASK)
            
            Log.d(TAG, "GATT 연결 호출 완료: ${System.currentTimeMillis() - startTime}ms")
        } else {
            // 프로덕션 코드 - 최소 로깅
            bluetoothGatt = device.connectGatt(context, false, gattCallback)
        }
    }
}
```

### 3. 연결 문제 디버깅 코드
```kotlin
// GATT 콜백에서 상태 코드 디버깅
override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
    val statusMessage = when(status) {
        BluetoothGatt.GATT_SUCCESS -> "GATT_SUCCESS"
        0x01 -> "GATT_CONN_L2C_FAILURE"
        0x08 -> "GATT_CONN_TIMEOUT"
        0x13 -> "GATT_CONN_TERMINATE_PEER_USER"
        0x16 -> "GATT_CONN_TERMINATE_LOCAL_HOST"
        0x3E -> "GATT_CONN_FAIL_ESTABLISH" 
        0x22 -> "GATT_CONN_LMP_TIMEOUT"
        0x0100 -> "GATT_CONN_CANCEL"
        0x0085 -> "GATT_ERROR"
        else -> "Unknown status code: $status"
    }
    
    val stateMessage = when(newState) {
        BluetoothProfile.STATE_CONNECTED -> "CONNECTED"
        BluetoothProfile.STATE_CONNECTING -> "CONNECTING"
        BluetoothProfile.STATE_DISCONNECTED -> "DISCONNECTED" 
        BluetoothProfile.STATE_DISCONNECTING -> "DISCONNECTING"
        else -> "Unknown state: $newState"
    }
    
    Log.d(TAG, "onConnectionStateChange: status=$statusMessage, newState=$stateMessage")
    
    // 기존 연결 상태 처리 코드...
}
```

## 🔧 유용한 디버깅 기법

### 1. 연결 진단 도구 

#### BLE 스캔 디버깅
```kotlin
fun startDebugScan() {
    val scanSettings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .setReportDelay(0)
        .build()
    
    val debugCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val rssi = result.rssi
            val scanRecord = result.scanRecord
            
            // RSSI 값으로 대략적인 거리 추정
            val distance = calculateDistance(rssi)
            
            Log.d(TAG, "장치: ${device.address} (${device.name ?: "Unknown"}) " +
                    "RSSI: ${rssi}dBm (~${String.format("%.2f", distance)}m)")
            
            // 광고 데이터 확인
            scanRecord?.let {
                Log.d(TAG, "서비스 UUID: ${it.serviceUuids}")
                Log.d(TAG, "장치 이름: ${it.deviceName}")
                Log.d(TAG, "제조사 데이터: ${bytesToHex(it.manufacturerSpecificData?.valueAt(0) ?: byteArrayOf())}")
            }
        }
        
        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "스캔 실패: $errorCode - ${getScanErrorMessage(errorCode)}")
        }
    }
    
    try {
        bluetoothAdapter?.bluetoothLeScanner?.startScan(null, scanSettings, debugCallback)
    } catch (e: Exception) {
        Log.e(TAG, "스캔 시작 오류", e)
    }
}

private fun getScanErrorMessage(errorCode: Int): String = when(errorCode) {
    ScanCallback.SCAN_FAILED_ALREADY_STARTED -> "이미 스캔 중"
    ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED -> "앱 등록 실패"
    ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED -> "기능 지원 안됨"
    ScanCallback.SCAN_FAILED_INTERNAL_ERROR -> "내부 오류"
    else -> "알 수 없는 오류"
}

// RSSI 기반 거리 추정 (대략적)
private fun calculateDistance(rssi: Int): Double {
    val txPower = -59 // 일반적인 BLE 장치의 1m 기준 RSSI
    return if (rssi == 0) {
        -1.0
    } else {
        val ratio = rssi * 1.0 / txPower
        if (ratio < 1.0) {
            Math.pow(ratio, 10.0)
        } else {
            0.89976 * Math.pow(ratio, 7.7095) + 0.111
        }
    }
}

// 바이트 배열을 16진수 문자열로 변환
private fun bytesToHex(bytes: ByteArray): String {
    val hexChars = "0123456789ABCDEF".toCharArray()
    val result = StringBuilder(bytes.size * 2)
    
    bytes.forEach { b ->
        result.append(hexChars[b.toInt() shr 4 and 0xF])
        result.append(hexChars[b.toInt() and 0xF])
        result.append(' ')
    }
    
    return result.toString()
}
```

### 2. BLE 데이터 검사

#### 데이터 페이로드 분석
```kotlin
fun inspectCharacteristic(characteristic: BluetoothGattCharacteristic) {
    val uuid = characteristic.uuid.toString()
    val value = characteristic.value
    val stringValue = value?.let { String(it, Charset.forName("UTF-8")) } ?: "null"
    val hexValue = value?.joinToString("") { String.format("%02X", it) } ?: "null"
    val permissions = parsePermissions(characteristic.permissions)
    val properties = parseProperties(characteristic.properties)
    
    Log.d(TAG, """
        Characteristic:
        - UUID: $uuid
        - 값 (String): $stringValue
        - 값 (Hex): $hexValue
        - 권한: $permissions
        - 속성: $properties
    """.trimIndent())
}

private fun parsePermissions(permissions: Int): String {
    val result = mutableListOf<String>()
    
    if (permissions and BluetoothGattCharacteristic.PERMISSION_READ != 0) result.add("READ")
    if (permissions and BluetoothGattCharacteristic.PERMISSION_WRITE != 0) result.add("WRITE")
    if (permissions and BluetoothGattCharacteristic.PERMISSION_READ_ENCRYPTED != 0) result.add("READ_ENCRYPTED")
    if (permissions and BluetoothGattCharacteristic.PERMISSION_WRITE_ENCRYPTED != 0) result.add("WRITE_ENCRYPTED")
    
    return result.joinToString(", ")
}

private fun parseProperties(properties: Int): String {
    val result = mutableListOf<String>()
    
    if (properties and BluetoothGattCharacteristic.PROPERTY_READ != 0) result.add("READ")
    if (properties and BluetoothGattCharacteristic.PROPERTY_WRITE != 0) result.add("WRITE")
    if (properties and BluetoothGattCharacteristic.PROPERTY_NOTIFY != 0) result.add("NOTIFY")
    if (properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) result.add("INDICATE")
    if (properties and BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE != 0) result.add("WRITE_NO_RESPONSE")
    if (properties and BluetoothGattCharacteristic.PROPERTY_SIGNED_WRITE != 0) result.add("SIGNED_WRITE")
    
    return result.joinToString(", ")
}
```

## 📊 성능 최적화

### 1. BLE 작업 최적화

#### MTU 크기 최적화
```kotlin
// MTU 크기 협상 (더 큰 데이터 패킷)
fun requestLargerMtu(gatt: BluetoothGatt) {
    val success = gatt.requestMtu(512)  // 최대 512 바이트 요청
    Log.d(TAG, "MTU 요청 ${if (success) "성공" else "실패"}")
}

// MTU 응답 콜백
override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
    if (status == BluetoothGatt.GATT_SUCCESS) {
        Log.d(TAG, "MTU 변경됨: $mtu")
    } else {
        Log.e(TAG, "MTU 변경 실패: $status")
    }
}
```

#### 연결 파라미터 최적화
```kotlin
// 연결 우선순위 설정
fun requestHighPriority(gatt: BluetoothGatt) {
    // 고속 연결
    val success = gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_HIGH)
    Log.d(TAG, "연결 우선순위 요청 ${if (success) "성공" else "실패"}")
    
    // 데이터 전송 후 다시 저전력 모드로 전환
    Handler(Looper.getMainLooper()).postDelayed({
        gatt.requestConnectionPriority(BluetoothGatt.CONNECTION_PRIORITY_BALANCED)
    }, 5000)
}
```

### 2. 앱 메모리 최적화

#### 데이터 버퍼링
```kotlin
class MessageBuffer {
    private val maxBufferSize = 100
    private val messages = mutableListOf<String>()
    
    // 메시지 추가 (오래된 메시지 자동 제거)
    fun addMessage(message: String) {
        synchronized(messages) {
            messages.add(message)
            if (messages.size > maxBufferSize) {
                messages.removeAt(0)
            }
        }
    }
    
    fun getAllMessages(): List<String> {
        synchronized(messages) {
            return messages.toList()
        }
    }
    
    // 모든 메시지 지우기
    fun clear() {
        synchronized(messages) {
            messages.clear()
        }
    }
}
```

## 🛡️ 보안 및 개인정보 디버깅

### 1. 권한 확인
```kotlin
fun checkAllPermissions(context: Context): Map<String, Boolean> {
    val requiredPermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
    
    return requiredPermissions.associateWith { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}
```

### 2. BLE 암호화 검증
```kotlin
fun checkSecurityLevel(gatt: BluetoothGatt): String {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return when (gatt.connectionSecurityLevel) {
            BluetoothGatt.CONNECTION_SECURITY_LEVEL_SECURE_CONNECTION -> "LE Secure Connections (높은 보안)"
            BluetoothGatt.CONNECTION_SECURITY_LEVEL_AUTHENTICATED -> "인증됨 (중간 보안)"
            BluetoothGatt.CONNECTION_SECURITY_LEVEL_ENCRYPTED -> "암호화됨 (기본 보안)"
            BluetoothGatt.CONNECTION_SECURITY_LEVEL_NONE -> "보안 없음"
            else -> "알 수 없음"
        }
    } else {
        return "Android S 미만에서는 보안 수준 확인 불가"
    }
}
```

---

**문서 버전**: 1.0  
**작성일**: 2025-10-13  
**작성자**: M5Stack LLM Project Team
