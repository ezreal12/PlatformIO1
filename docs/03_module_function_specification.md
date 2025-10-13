# 모듈/기능 명세서 (Module and Function Specification)

## 개요

본 문서는 M5Stack Core3 + LLM Module + Android BLE App 시스템을 구성하는 각 모듈과 기능들의 상세한 명세를 제공합니다. 하드웨어 모듈부터 소프트웨어 API, 그리고 BLE 통신 프로토콜까지 시스템의 모든 구성 요소를 포괄적으로 다룹니다.

## 1. 하드웨어 모듈 명세

### 1.1 M5Stack Core3 하드웨어 모듈

#### 1.1.1 메인 프로세서 모듈
| 항목 | 사양 |
|------|------|
| **MCU** | ESP32-S3 (Dual-core Xtensa LX7) |
| **클럭 속도** | 240MHz |
| **SRAM** | 320KB |
| **PSRAM** | 8MB |
| **Flash 메모리** | 16MB |
| **Wi-Fi** | IEEE 802.11 b/g/n |
| **Bluetooth** | Bluetooth 5.0 (BLE Only, Classic 미지원) |

#### 1.1.2 디스플레이 모듈
```cpp
// 디스플레이 사양
해상도: 320 × 240 픽셀
크기: 2.0 인치 IPS LCD
터치: 정전식 터치스크린
드라이버: ILI9342C
인터페이스: SPI
```

**제어 API:**
```cpp
#include <M5Unified.h>

// 기본 디스플레이 초기화
M5.Display.begin();
M5.Display.setRotation(1);  // 화면 회전 (0-3)
M5.Display.setBrightness(200);  // 밝기 설정 (0-255)

// 텍스트 출력
M5.Display.setTextSize(2);
M5.Display.setTextColor(TFT_WHITE, TFT_BLACK);
M5.Display.println("Hello, World!");

// 그래픽 출력
M5.Display.fillCircle(160, 120, 50, TFT_RED);
M5.Display.drawRect(50, 50, 100, 80, TFT_BLUE);

// 터치 입력
auto touch = M5.Display.getTouch();
if (touch.wasPressed()) {
    Serial.printf("Touch: x=%d, y=%d\n", touch.x, touch.y);
}
```

#### 1.1.3 오디오 모듈

**스피커 서브시스템:**
| 컴포넌트 | 사양 |
|----------|------|
| **앰프** | AW88298 (16-bit I2S) |
| **출력 파워** | 1W |
| **주파수 응답** | 300Hz - 5kHz |
| **인터페이스** | I2S |

**마이크 서브시스템:**
| 컴포넌트 | 사양 |
|----------|------|
| **코덱** | ES7210 |
| **채널** | 듀얼 마이크 (스테레오) |
| **샘플링** | 16kHz, 16-bit |
| **인터페이스** | I2S |

**오디오 제어 API:**
```cpp
// 스피커 제어
M5.Speaker.begin();
M5.Speaker.setVolume(200);  // 볼륨 설정 (0-255)
M5.Speaker.tone(1000, 500); // 1000Hz 톤을 500ms 재생

// 마이크 제어
M5.Mic.begin();
if (M5.Mic.isEnabled()) {
    size_t bytes_read;
    int16_t* audio_buffer = (int16_t*)malloc(1024 * sizeof(int16_t));
    M5.Mic.read(audio_buffer, 1024, &bytes_read);
}
```

#### 1.1.4 센서 모듈

**6축 IMU (BMI270):**
```cpp
// IMU 데이터 읽기
auto imu = M5.Imu.getImuData();
Serial.printf("Accel: x=%.2f, y=%.2f, z=%.2f\n", 
              imu.accel.x, imu.accel.y, imu.accel.z);
Serial.printf("Gyro: x=%.2f, y=%.2f, z=%.2f\n", 
              imu.gyro.x, imu.gyro.y, imu.gyro.z);
```

**지자기 센서 (BMM150):**
```cpp
// 지자기 데이터 읽기
auto mag = M5.Imu.getMagData();
Serial.printf("Mag: x=%.2f, y=%.2f, z=%.2f\n", 
              mag.x, mag.y, mag.z);
```

**근접/조도 센서 (LTR-553ALS-WA):**
```cpp
// 근접 및 조도 센서 (I2C 0x23)
// Core3에서 직접 제어 가능
```

#### 1.1.5 카메라 모듈 (GC0308)
```cpp
// 카메라 사양
해상도: 640 × 480 (VGA)
인터페이스: I2C (제어) + 병렬 데이터
프레임레이트: 최대 30fps
```

#### 1.1.6 전원 관리 모듈 (AXP2101)

**배터리 관리:**
```cpp
// 배터리 상태 확인
M5.Power.begin();
int battery_level = M5.Power.getBatteryLevel();  // 0-100%
bool is_charging = M5.Power.isCharging();
float voltage = M5.Power.getBatteryVoltage();

// 전원 제어
M5.Power.powerOff();        // 전원 끄기
M5.Power.deepSleep(60);     // 60초 딥슬립
```

#### 1.1.7 실시간 클럭 모듈 (BM8563)
```cpp
#include <time.h>

// RTC 설정 및 읽기
M5.Rtc.begin();

// 시간 설정
rtc_time_t time_struct;
time_struct.hours = 15;
time_struct.minutes = 30;
time_struct.seconds = 0;
M5.Rtc.setTime(&time_struct);

// 시간 읽기
M5.Rtc.getTime(&time_struct);
Serial.printf("Time: %02d:%02d:%02d\n", 
              time_struct.hours, time_struct.minutes, time_struct.seconds);
```

### 1.2 LLM Module 하드웨어 모듈

#### 1.2.1 메인 프로세서 (AX630C)
| 항목 | 사양 |
|------|------|
| **CPU** | Dual-core Cortex-A53 @ 1.2GHz |
| **NPU** | 3.2 TOPS @INT8 |
| **메모리** | 4GB LPDDR4 |
| **저장소** | 32GB eMMC |
| **OS** | Ubuntu 시스템 |

#### 1.2.2 AI 가속기
```
NPU 사양:
- 3.2 TOPS @INT8 연산 성능
- Transformer 모델 네이티브 지원
- 병렬 다중 모델 로딩 지원
- 하드웨어 가속 전용 메모리: 3GB
```

## 2. 소프트웨어 모듈 명세

### 2.1 M5Unified 라이브러리 모듈

#### 2.1.1 핵심 네임스페이스
```cpp
// M5Unified의 주요 네임스페이스 구조
namespace m5 {
    extern M5Display Display;    // 디스플레이 제어
    extern M5Speaker Speaker;    // 스피커 제어
    extern M5Mic Mic;           // 마이크 제어
    extern M5Power Power;       // 전원 관리
    extern M5Imu Imu;          // IMU 센서
    extern M5Rtc Rtc;          // 실시간 클럭
    extern M5Touch Touch;      // 터치 입력
}
```

#### 2.1.2 시스템 초기화
```cpp
#include <M5Unified.h>

void setup() {
    // 자동 하드웨어 감지 및 초기화
    auto cfg = M5.config();
    
    // 선택적 설정
    cfg.serial_baudrate = 115200;
    cfg.clear_display = true;
    cfg.output_power = true;
    cfg.internal_imu = true;
    cfg.internal_rtc = true;
    cfg.internal_spk = true;
    cfg.internal_mic = true;
    
    M5.begin(cfg);
}

void loop() {
    // 주기적 업데이트 (버튼, 터치, IMU 등)
    M5.update();
}
```

### 2.2 BLE 통신 모듈 (NimBLE-Arduino)

#### 2.2.1 BLE 서버 구성
```cpp
#include <NimBLEDevice.h>
#include <NimBLEServer.h>
#include <NimBLEUtils.h>

class BLEManager {
private:
    // Nordic UART Service UUID
    static const char* SERVICE_UUID;        // "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
    static const char* CHAR_UUID_RX;        // "6E400002-B5A3-F393-E0A9-E50E24DCCA9E" 
    static const char* CHAR_UUID_TX;        // "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"
    
    NimBLEServer* pServer;
    NimBLEService* pService;
    NimBLECharacteristic* pTxCharacteristic;
    NimBLECharacteristic* pRxCharacteristic;
    
public:
    bool begin(const String& deviceName = "M5Stack-Core3");
    bool isConnected();
    bool sendMessage(const String& message);
    void setConnectionCallback(std::function<void(bool)> callback);
    void setMessageCallback(std::function<void(const String&)> callback);
    void update();
};
```

#### 2.2.2 BLE 서비스 명세
| 구분 | UUID | 속성 | 설명 |
|------|------|------|------|
| **Service** | `6E400001-B5A3-F393-E0A9-E50E24DCCA9E` | - | Nordic UART Service |
| **RX Char** | `6E400002-B5A3-F393-E0A9-E50E24DCCA9E` | WRITE | Android → ESP32 데이터 수신 |
| **TX Char** | `6E400003-B5A3-F393-E0A9-E50E24DCCA9E` | NOTIFY | ESP32 → Android 데이터 송신 |

#### 2.2.3 BLE 초기화 및 사용법
```cpp
BLEManager btManager("M5Stack-Core3");

void setup() {
    M5.begin();
    Serial.begin(115200);
    
    // BLE 초기화
    if (!btManager.begin()) {
        Serial.println("BLE 초기화 실패!");
        return;
    }
    
    // 연결 상태 콜백 설정
    btManager.setConnectionCallback([](bool connected) {
        if (connected) {
            Serial.println("Android 앱이 연결되었습니다!");
            M5.Display.println("[BT] Connected!");
        } else {
            Serial.println("Android 앱 연결이 끊어졌습니다.");
            M5.Display.println("[BT] Disconnected");
        }
    });
    
    // 메시지 수신 콜백 설정
    btManager.setMessageCallback([](const String& message) {
        Serial.println("수신된 메시지: " + message);
        M5.Display.println("[RX] " + message);
    });
}

void loop() {
    btManager.update();
    
    // 주기적으로 데이터 전송 예제
    static unsigned long lastSend = 0;
    if (millis() - lastSend > 5000) {
        String status = "Heap: " + String(ESP.getFreeHeap()) + " bytes";
        btManager.sendMessage(status);
        lastSend = millis();
    }
    
    delay(100);
}
```

#### 2.2.4 메시지 분할 전송
BLE MTU 제한(최대 512바이트)을 위한 대용량 메시지 처리:
```cpp
bool BLEManager::sendLargeMessage(const String& message) {
    const size_t MTU_SIZE = 500;  // 안전 마진 확보
    size_t totalLength = message.length();
    size_t sentBytes = 0;
    
    while (sentBytes < totalLength) {
        size_t chunkSize = min(MTU_SIZE, totalLength - sentBytes);
        String chunk = message.substring(sentBytes, sentBytes + chunkSize);
        
        if (!pTxCharacteristic->setValue(chunk.c_str())) {
            return false;
        }
        pTxCharacteristic->notify();
        
        sentBytes += chunkSize;
        delay(10);  // 수신측 처리 시간 확보
    }
    
    return true;
}
```

### 2.3 M5Module-LLM 라이브러리 모듈

#### 2.2.1 메인 클래스 구조
```cpp
class M5ModuleLLM {
public:
    // 시스템 제어
    ApiSys sys;                 // 시스템 명령어
    
    // AI 기능 모듈
    ApiKws kws;                 // 키워드 웨이크 감지
    ApiAsr asr;                 // 음성 인식
    ApiLlm llm;                 // 대형 언어 모델
    ApiTts tts;                 // 텍스트 음성 변환
    ApiVlm vlm;                 // 비전-언어 모델
    
    // 오디오/비디오
    ApiAudio audio;             // 오디오 제어
    ApiCamera camera;           // 카메라 제어
    
    // 메시지 관리
    ModuleMsg msg;              // 응답 메시지 관리
    
    // 기본 함수
    bool begin(Stream* targetPort);
    bool checkConnection();
    void update();
};
```

#### 2.2.2 시스템 제어 모듈 (ApiSys)

**기능:**
- 시스템 핑 테스트
- 모듈 재시작/재부팅
- 상태 확인

**API 사용 예제:**
```cpp
M5ModuleLLM module_llm;

void setup() {
    // UART 초기화 (Core3: GPIO 17=TX, 18=RX)
    Serial2.begin(115200, SERIAL_8N1, 18, 17);
    module_llm.begin(&Serial2);
    
    // 연결 확인
    if (module_llm.checkConnection()) {
        Serial.println("LLM Module 연결됨");
    }
    
    // 시스템 제어
    module_llm.sys.reset();     // 모듈 재시작
    delay(2000);
    
    // module_llm.sys.reboot();   // 시스템 재부팅
}
```

#### 2.2.3 키워드 웨이크 모듈 (ApiKws)

**기능:**
- 웨이크워드 감지
- 사용자 정의 키워드 등록
- 감지 임계값 조정

**설정 구조체:**
```cpp
struct ApiKwsSetupConfig_t {
    String kws_words = "HELLO";        // 웨이크워드
    String input = "audio.pcm";        // 입력 오디오 형식
    String response_format = "kws.1000"; // 응답 형식
    bool enoutput = true;              // 출력 활성화
};
```

**사용 예제:**
```cpp
void setup() {
    // KWS 설정
    ApiKwsSetupConfig_t kws_config;
    kws_config.kws_words = "HELLO";
    
    String kws_work_id = module_llm.kws.setup(kws_config);
    Serial.println("KWS Work ID: " + kws_work_id);
    
    // KWS 시작
    module_llm.kws.inference(kws_work_id, "start");
}

void loop() {
    module_llm.update();
    
    // KWS 이벤트 확인
    if (module_llm.msg.getSize() > 0) {
        auto response = module_llm.msg.getList().back();
        if (response.role == "kws") {
            Serial.println("웨이크워드 감지됨!");
        }
    }
}
```

#### 2.2.4 음성 인식 모듈 (ApiAsr)

**기능:**
- 실시간 음성 인식
- 다국어 지원
- 스트리밍 인식

**설정 구조체:**
```cpp
struct ApiAsrSetupConfig_t {
    String input = "audio.pcm";           // 입력 오디오
    String language = "zh";               // 언어 (zh/en/ja/ko)
    String response_format = "asr.utf-8.stream";
    bool enoutput = true;
    int max_input_len = 10;              // 최대 입력 길이 (초)
};
```

**사용 예제:**
```cpp
String asr_work_id;

void setup() {
    // ASR 설정
    ApiAsrSetupConfig_t asr_config;
    asr_config.language = "ko";  // 한국어 설정
    asr_config.max_input_len = 5;
    
    asr_work_id = module_llm.asr.setup(asr_config);
}

void startSpeechRecognition() {
    module_llm.asr.inference(asr_work_id, "start");
}

void stopSpeechRecognition() {
    module_llm.asr.inference(asr_work_id, "stop");
}
```

#### 2.2.5 대형 언어 모델 모듈 (ApiLlm)

**기능:**
- 텍스트 생성 및 대화
- 컨텍스트 유지
- 스트리밍 응답

**설정 구조체:**
```cpp
struct ApiLlmSetupConfig_t {
    String prompt = "";                    // 시스템 프롬프트
    String model = "qwen2.5-0.5B-prefill-20e";  // 모델 선택
    String response_format = "llm.utf-8.stream";
    String input = "[\"llm.utf-8\", \"kws.1000\"]";
    bool enoutput = true;
    int max_token_len = 127;              // 최대 토큰 길이
};
```

**사용 예제:**
```cpp
String llm_work_id;

void setup() {
    // LLM 설정
    ApiLlmSetupConfig_t llm_config;
    llm_config.prompt = "당신은 도움이 되는 AI 어시스턴트입니다.";
    llm_config.max_token_len = 200;
    
    llm_work_id = module_llm.llm.setup(llm_config);
}

// 동기식 추론 (블로킹)
void askQuestion(String question) {
    module_llm.llm.inferenceAndWaitResult(
        llm_work_id, 
        question,
        [](String& result) {
            Serial.print(result);  // 실시간 응답 출력
        },
        10000  // 10초 타임아웃
    );
}

// 비동기식 추론 (논블로킹)
void askQuestionAsync(String question) {
    module_llm.llm.inference(llm_work_id, question);
    
    // loop()에서 응답 확인
    // module_llm.update()와 msg 체크 필요
}
```

#### 2.2.6 텍스트 음성 변환 모듈 (ApiTts)

**기능:**
- 다양한 음성 합성
- 감정 및 톤 조절
- 실시간 스트리밍 재생

**설정 구조체:**
```cpp
struct ApiTtsSetupConfig_t {
    String input = "tts.utf-8";
    String response_format = "audio.pcm";
    bool enoutput = true;
    int speaker_id = 3;                   // 화자 ID
    String language = "zh";               // 언어
};
```

**사용 예제:**
```cpp
String tts_work_id;

void setup() {
    // TTS 설정
    ApiTtsSetupConfig_t tts_config;
    tts_config.language = "ko";
    tts_config.speaker_id = 1;  // 원하는 화자 선택
    
    tts_work_id = module_llm.tts.setup(tts_config);
}

void speakText(String text) {
    module_llm.tts.inference(tts_work_id, text);
}
```

#### 2.2.7 통합 음성 어시스턴트 모듈

**VoiceAssistant 클래스:**
```cpp
class M5ModuleLLM_VoiceAssistant {
public:
    // 초기화
    int begin(String wake_word = "HELLO");
    
    // 콜백 등록
    void onAsrDataInput(std::function<void(String, bool, int)> callback);
    void onLlmDataInput(std::function<void(String, bool, int)> callback);
    void onTtsDataInput(std::function<void(String, bool, int)> callback);
    
    // 업데이트
    void update();
};
```

**완전한 음성 어시스턴트 예제:**
```cpp
#include <M5Unified.h>
#include <M5ModuleLLM.h>

M5ModuleLLM module_llm;
M5ModuleLLM_VoiceAssistant voice_assistant(&module_llm);

// ASR 콜백 (음성 인식 결과)
void onAsrResult(String data, bool isFinish, int index) {
    M5.Display.setTextColor(TFT_GREEN);
    M5.Display.printf("사용자: %s\n", data.c_str());
    
    if (isFinish) {
        M5.Display.setTextColor(TFT_YELLOW);
        M5.Display.print("AI: ");
    }
}

// LLM 콜백 (AI 응답)
void onLlmResult(String data, bool isFinish, int index) {
    M5.Display.print(data);
    
    if (isFinish) {
        M5.Display.println();
    }
}

void setup() {
    M5.begin();
    M5.Display.setTextSize(2);
    M5.Display.setTextScroll(true);
    
    // LLM Module 초기화
    Serial2.begin(115200, SERIAL_8N1, 18, 17);
    module_llm.begin(&Serial2);
    
    // 연결 확인
    while (!module_llm.checkConnection()) {
        M5.Display.println("LLM Module 연결 대기...");
        delay(1000);
    }
    
    // 음성 어시스턴트 시작
    voice_assistant.begin("안녕");  // 한국어 웨이크워드
    voice_assistant.onAsrDataInput(onAsrResult);
    voice_assistant.onLlmDataInput(onLlmResult);
    
    M5.Display.println("음성 어시스턴트 준비완료!");
    M5.Display.println("'안녕'이라고 말해보세요.");
}

void loop() {
    M5.update();
    voice_assistant.update();
}
```

## 3. Android BLE 앱 모듈

### 3.1 Android 앱 아키텍처

#### 3.1.1 주요 컴포넌트
```kotlin
// MainActivity.kt - 메인 액티비티
class MainActivity : AppCompatActivity() {
    private lateinit var bleManager: BLEManager
    private lateinit var uiController: UIController
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        
        bleManager = BLEManager(this)
        uiController = UIController(this)
        
        setupBLECallbacks()
        setupUICallbacks()
    }
}
```

#### 3.1.2 BLE 매니저 클래스
```kotlin
class BLEManager(private val context: Context) {
    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var isConnected = false
    
    companion object {
        const val SERVICE_UUID = "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
        const val CHAR_UUID_TX = "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"  // ESP32→Android
        const val CHAR_UUID_RX = "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"  // Android→ESP32
    }
    
    fun startScan(): Boolean
    fun connectToDevice(device: BluetoothDevice): Boolean
    fun sendMessage(message: String): Boolean
    fun disconnect()
    
    // 콜백 인터페이스
    interface BLECallback {
        fun onDeviceFound(device: BluetoothDevice, rssi: Int)
        fun onConnected()
        fun onDisconnected()
        fun onMessageReceived(message: String)
        fun onError(error: String)
    }
}
```

### 3.2 Android 앱 기능 명세

#### 3.2.1 BLE 디바이스 스캔
```kotlin
fun startScan() {
    val scanFilter = ScanFilter.Builder()
        .setServiceUuid(ParcelUuid.fromString(SERVICE_UUID))
        .build()
    
    val scanSettings = ScanSettings.Builder()
        .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
        .build()
    
    bluetoothAdapter?.bluetoothLeScanner?.startScan(
        listOf(scanFilter), 
        scanSettings, 
        scanCallback
    )
}

private val scanCallback = object : ScanCallback() {
    override fun onScanResult(callbackType: Int, result: ScanResult) {
        super.onScanResult(callbackType, result)
        callback?.onDeviceFound(result.device, result.rssi)
    }
}
```

#### 3.2.2 GATT 연결 및 서비스 발견
```kotlin
private val gattCallback = object : BluetoothGattCallback() {
    override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
        when (newState) {
            BluetoothProfile.STATE_CONNECTED -> {
                isConnected = true
                gatt.discoverServices()
            }
            BluetoothProfile.STATE_DISCONNECTED -> {
                isConnected = false
                callback?.onDisconnected()
            }
        }
    }
    
    override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
        if (status == BluetoothGatt.GATT_SUCCESS) {
            setupCharacteristics(gatt)
            callback?.onConnected()
        }
    }
    
    override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
        val receivedData = String(characteristic.value, Charsets.UTF_8)
        callback?.onMessageReceived(receivedData)
    }
}
```

#### 3.2.3 메시지 송수신
```kotlin
fun sendMessage(message: String): Boolean {
    val service = bluetoothGatt?.getService(UUID.fromString(SERVICE_UUID))
    val characteristic = service?.getCharacteristic(UUID.fromString(CHAR_UUID_RX))
    
    return characteristic?.let {
        it.value = message.toByteArray(Charsets.UTF_8)
        bluetoothGatt?.writeCharacteristic(it) ?: false
    } ?: false
}

private fun setupCharacteristics(gatt: BluetoothGatt) {
    val service = gatt.getService(UUID.fromString(SERVICE_UUID))
    val txCharacteristic = service?.getCharacteristic(UUID.fromString(CHAR_UUID_TX))
    
    // TX Characteristic에 대한 알림 활성화
    txCharacteristic?.let {
        gatt.setCharacteristicNotification(it, true)
        val descriptor = it.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
        descriptor?.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        gatt.writeDescriptor(descriptor)
    }
}
```

### 3.3 Android 앱 UI 구성

#### 3.3.1 메인 레이아웃
```xml
<!-- activity_main.xml -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">
    
    <!-- BLE 연결 상태 -->
    <TextView android:id="@+id/statusText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="BLE 연결 대기 중..."
        android:padding="16dp" />
    
    <!-- 스캔 버튼 -->
    <Button android:id="@+id/scanButton"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="M5Stack 검색" />
    
    <!-- 메시지 입력 -->
    <EditText android:id="@+id/messageInput"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="메시지를 입력하세요..." />
    
    <!-- 전송 버튼 -->
    <Button android:id="@+id/sendButton"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="전송" />
    
    <!-- 메시지 로그 -->
    <ScrollView android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1">
        
        <TextView android:id="@+id/messageLog"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:fontFamily="monospace"
            android:padding="16dp" />
    </ScrollView>
    
</LinearLayout>
```

#### 3.3.2 권한 요청
```kotlin
// AndroidManifest.xml에 필요한 권한들
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
<uses-permission android:name="android.permission.BLUETOOTH_ADVERTISE" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />

// 런타임 권한 요청
private fun checkPermissions() {
    val permissions = arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT,
        Manifest.permission.ACCESS_FINE_LOCATION
    )
    
    ActivityCompat.requestPermissions(this, permissions, PERMISSION_REQUEST_CODE)
}
```

## 4. 통신 프로토콜 명세

### 3.1 UART 통신 규격

**물리적 연결:**
```
M5Stack Core3          LLM Module
GPIO 17 (TX) ---------> RX
GPIO 18 (RX) <--------- TX
GND         ----------- GND
5V          ----------- 5V (M-Bus 전원)
```

**통신 파라미터:**
```
Baud Rate: 115200
Data Bits: 8
Parity: None
Stop Bits: 1
Flow Control: None
```

### 3.2 JSON 명령 프로토콜

**기본 명령 구조:**
```json
{
    "request_id": "unique_session_id",
    "command": "api.function",
    "params": {
        // 명령별 파라미터
    }
}
```

**응답 구조:**
```json
{
    "request_id": "unique_session_id",
    "code": 0,  // 0: 성공, 기타: 에러 코드
    "data": {
        // 응답 데이터
    },
    "msg": "status_message"
}
```

### 3.3 주요 명령어 목록

| 명령어 | 기능 | 파라미터 |
|--------|------|----------|
| `sys.ping` | 연결 테스트 | 없음 |
| `sys.reset` | 소프트 리셋 | 없음 |
| `sys.reboot` | 하드 리부팅 | 없음 |
| `kws.setup` | KWS 초기화 | wake_word, threshold |
| `asr.setup` | ASR 초기화 | language, max_length |
| `llm.setup` | LLM 초기화 | model, prompt, max_tokens |
| `tts.setup` | TTS 초기화 | voice_id, language |
| `*.inference` | 추론 실행 | work_id, input_data |

## 4. 성능 및 제한사항

### 4.1 성능 지표

**LLM 추론 성능:**
```
모델: Qwen2.5-0.5B
토큰 생성 속도: ~50 tokens/second
응답 지연시간: < 500ms (일반 질문)
최대 컨텍스트: 2048 토큰
```

**오디오 처리:**
```
ASR 지연시간: < 200ms
TTS 생성 속도: 실시간 (1x)
오디오 샘플링: 16kHz, 16-bit
```

### 4.2 메모리 사용량

**Core3 메모리:**
```cpp
// 일반적인 메모리 사용량
SRAM 사용: ~150KB (기본 애플리케이션)
PSRAM 사용: ~500KB (디스플레이 버퍼)
Flash 사용: ~500KB (라이브러리 포함)
```

**LLM Module 메모리:**
```
모델 로딩: ~800MB (Qwen2.5-0.5B)
시스템 예약: ~200MB
사용 가능: ~3GB (NPU 가속용)
```

### 4.3 전력 소모

| 모드 | Core3 | LLM Module | 총합 |
|------|-------|------------|------|
| **대기** | ~100mA | ~500mA | ~600mA |
| **AI 추론** | ~200mA | ~1000mA | ~1200mA |
| **최대 성능** | ~300mA | ~1300mA | ~1600mA |

### 4.4 제한사항

**하드웨어 제한:**
- 배터리 수명: 연속 AI 대화 2-3시간
- 저장공간: eMMC 32GB (모델 업데이트 고려)
- 네트워크: Wi-Fi만 지원 (셀룰러 없음)

**소프트웨어 제한:**
- 동시 모델 로딩: 최대 3개
- 최대 토큰 길이: 2048 토큰
- 지원 언어: 중국어, 영어, 일본어, 한국어

**환경 제한:**
- 동작 온도: -10°C ~ +60°C  
- 습도: 5% ~ 95% (비응축)
- 소음 환경: 60dB 이하 권장 (음성 인식)

## 5. 확장성 및 커스터마이징

### 5.1 하드웨어 확장

**M5Stack 생태계 호환성:**
```cpp
// Grove 센서 연결 (Port A/B)
// Port A: GPIO 32, 33 (I2C/GPIO)
// Port B: GPIO 26, 36 (I2C/GPIO/ADC)

// 예: 환경센서 연결
#include "M5_ENV.h"
SHT30 sht30;
QMP6988 qmp6988;

void setup() {
    M5.begin();
    Wire.begin(32, 33);  // Port A I2C
    sht30.begin();
    qmp6988.begin();
}
```

### 5.2 소프트웨어 확장

**커스텀 AI 모델 로딩:**
```cpp
// 사용자 정의 모델 설정
ApiLlmSetupConfig_t custom_config;
custom_config.model = "custom-model-v1.0";
custom_config.prompt = "특화된 도메인 프롬프트";

String work_id = module_llm.llm.setup(custom_config);
```

**플러그인 아키텍처:**
```cpp
// 기능별 플러그인 클래스
class WeatherPlugin {
public:
    void handleQuery(String query) {
        // 날씨 관련 쿼리 처리
    }
};

class IoTControlPlugin {
public:
    void controlDevice(String device, String action) {
        // IoT 장치 제어
    }
};
```

### 5.3 BLE 통신 확장

**추가 BLE 서비스:**
```cpp
// 사용자 정의 BLE 서비스 추가
class CustomBLEService {
private:
    static const char* SENSOR_SERVICE_UUID;  // "12345678-1234-1234-1234-123456789abc"
    
public:
    void addSensorData(float temperature, float humidity) {
        // 센서 데이터를 BLE Characteristic으로 전송
    }
    
    void addStatusInfo(String status) {
        // 시스템 상태를 BLE로 전송  
    }
};
```

**Android 앱 확장:**
```kotlin
// 추가 기능 구현
class ExtendedBLEManager : BLEManager {
    fun subscribeToSensorData()  // 센서 데이터 구독
    fun requestSystemStatus()    // 시스템 상태 요청
    fun sendVoiceCommand(audio: ByteArray)  // 음성 명령 전송
}
```

---

**문서 버전**: 2.0  
**최종 수정**: 2025-01-13  
**작성자**: 개발팀  
**주요 변경사항**: BLE 통신 및 Android 앱 모듈 명세 추가

**다음 단계**: [비즈니스 로직/도메인 지식](./04_business_logic_domain_knowledge.md) 참조
