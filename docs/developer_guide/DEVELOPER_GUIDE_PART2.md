# 🚀 M5Stack Core3 + LLM Module 개발 가이드 - Part 2: 코딩 기법과 패턴

## 📖 목차
1. [C++ 프로그래밍 패턴](#c-프로그래밍-패턴)
2. [Arduino 코딩 컨벤션](#arduino-코딩-컨벤션)
3. [메모리 관리 기법](#메모리-관리-기법)
4. [에러 처리 방법](#에러-처리-방법)
5. [코드 구조화 패턴](#코드-구조화-패턴)

---

## 💡 C++ 프로그래밍 패턴

### 1. 상태 머신 패턴 (State Machine)
웹의 Redux와 비슷한 상태 관리 패턴입니다.

```cpp
// 상태 정의 (React의 state와 비슷)
enum AppState {
    STATE_INIT,
    STATE_CONNECTING,
    STATE_READY,
    STATE_PROCESSING,
    STATE_ERROR
};

AppState currentState = STATE_INIT;

void loop() {
    switch(currentState) {
        case STATE_INIT:
            handleInit();
            break;
        case STATE_CONNECTING:
            handleConnecting();
            break;
        case STATE_READY:
            handleReady();
            break;
        case STATE_PROCESSING:
            handleProcessing();
            break;
        case STATE_ERROR:
            handleError();
            break;
    }
}

// 상태 전환 함수 (Redux의 reducer와 비슷)
void setState(AppState newState) {
    Serial.printf("State: %d -> %d\n", currentState, newState);
    currentState = newState;
}
```

### 2. 콜백 패턴 (Callback Pattern)
JavaScript의 Promise/async-await와 비슷한 비동기 처리입니다.

```cpp
// 함수 포인터 타입 정의 (TypeScript의 function type과 비슷)
typedef void (*CallbackFunction)(String result);

// 비동기 함수 (fetch API와 비슷)
void sendLLMRequest(String question, CallbackFunction onSuccess, CallbackFunction onError) {
    int result = module_llm.llm.inferenceAndWaitResult(
        llm_work_id, 
        question.c_str(),
        [onSuccess](String& response) {
            onSuccess(response);  // 성공 콜백 실행
        }
    );
    
    if (result != MODULE_LLM_OK) {
        onError("LLM request failed");  // 에러 콜백 실행
    }
}

// 사용 예시
void setup() {
    sendLLMRequest(
        "Hello, world!",
        [](String result) {  // 성공 콜백 (then과 비슷)
            Serial.println("Success: " + result);
        },
        [](String error) {   // 에러 콜백 (catch와 비슷)
            Serial.println("Error: " + error);
        }
    );
}
```

### 3. 이벤트 기반 프로그래밍
Node.js의 EventEmitter와 비슷한 패턴입니다.

```cpp
// 이벤트 타입 정의
enum EventType {
    EVENT_BUTTON_PRESSED,
    EVENT_LLM_RESPONSE,
    EVENT_WIFI_CONNECTED,
    EVENT_ERROR
};

// 이벤트 핸들러 타입
typedef void (*EventHandler)(void* data);

// 이벤트 리스너 등록 (addEventListener와 비슷)
EventHandler eventHandlers[10];

void registerEventHandler(EventType type, EventHandler handler) {
    eventHandlers[type] = handler;
}

// 이벤트 발생 (emit과 비슷)
void emitEvent(EventType type, void* data) {
    if (eventHandlers[type] != nullptr) {
        eventHandlers[type](data);
    }
}

// 사용 예시
void setup() {
    registerEventHandler(EVENT_BUTTON_PRESSED, [](void* data) {
        Serial.println("Button pressed!");
    });
    
    registerEventHandler(EVENT_LLM_RESPONSE, [](void* data) {
        String* response = (String*)data;
        Serial.println("LLM: " + *response);
    });
}

void loop() {
    M5.update();
    
    if (M5.BtnA.wasPressed()) {
        emitEvent(EVENT_BUTTON_PRESSED, nullptr);
    }
}
```

---

## 📝 Arduino 코딩 컨벤션

### 1. 네이밍 컨벤션
```cpp
// 변수명: camelCase (JavaScript와 동일)
int sensorValue = 0;
String userName = "admin";
bool isConnected = false;

// 상수: UPPER_SNAKE_CASE (전통적인 C++ 방식)
const int MAX_RETRY_COUNT = 5;
const String DEFAULT_SSID = "MyWiFi";

// 함수명: camelCase
void initializeHardware() { }
bool checkConnection() { }
String formatMessage(String input) { }

// 클래스명: PascalCase
class SensorManager {
private:
    int _sensorPin;  // private 멤버는 언더스코어 prefix
    
public:
    void begin(int pin);
    int readValue();
};
```

### 2. 파일 구조 패턴
```cpp
// main.cpp 구조
#include <Arduino.h>
#include "config.h"      // 설정 상수
#include "hardware.h"    // 하드웨어 제어
#include "network.h"     // 네트워크 관련
#include "llm_manager.h" // LLM 관련

// 전역 변수는 최소화
M5ModuleLLM g_llmModule;
String g_workId;

// 함수 선언 (헤더 파일이 없을 경우)
void initializeSystem();
void handleUserInput();
void processLLMResponse(String response);

void setup() {
    Serial.begin(115200);
    initializeSystem();
}

void loop() {
    handleUserInput();
    delay(100);  // CPU 부하 방지
}

// 함수 구현
void initializeSystem() {
    M5.begin();
    // ... 초기화 로직
}
```

### 3. 디버그 매크로 패턴
```cpp
// config.h에서 디버그 레벨 정의
#define DEBUG_LEVEL 2

#if DEBUG_LEVEL >= 1
    #define DEBUG_PRINT(x) Serial.print(x)
    #define DEBUG_PRINTLN(x) Serial.println(x)
#else
    #define DEBUG_PRINT(x)
    #define DEBUG_PRINTLN(x)
#endif

#if DEBUG_LEVEL >= 2
    #define DEBUG_PRINTF(fmt, ...) Serial.printf(fmt, ##__VA_ARGS__)
#else
    #define DEBUG_PRINTF(fmt, ...)
#endif

// 사용 예시
void connectToLLM() {
    DEBUG_PRINTLN("Connecting to LLM...");
    
    if (module_llm.checkConnection()) {
        DEBUG_PRINTLN("✅ Connected!");
    } else {
        DEBUG_PRINTF("❌ Connection failed. Retry %d/%d\n", retry, MAX_RETRY);
    }
}
```

---

## 🧠 메모리 관리 기법

### 1. 스택 vs 힙 메모리
```cpp
void badMemoryUsage() {
    // ❌ 큰 배열을 스택에 할당 (스택 오버플로우 위험)
    char bigBuffer[10000];  
    
    // ❌ 동적 할당 후 해제 안함 (메모리 누수)
    char* ptr = (char*)malloc(1000);
    // free(ptr); <- 이거 안함
}

void goodMemoryUsage() {
    // ✅ 작은 배열은 스택에
    char smallBuffer[100];
    
    // ✅ 큰 데이터는 동적 할당하고 반드시 해제
    char* bigPtr = (char*)malloc(10000);
    if (bigPtr != nullptr) {
        // 사용 후 반드시 해제
        free(bigPtr);
        bigPtr = nullptr;  // 널포인터로 설정
    }
    
    // ✅ String 클래스 사용 (자동 메모리 관리)
    String message = "Hello";  // 자동으로 메모리 관리됨
}
```

### 2. PSRAM 활용 (ESP32-S3 전용)
```cpp
// PSRAM에 큰 데이터 저장
void* allocatePSRAM(size_t size) {
    void* ptr = ps_malloc(size);  // PSRAM에 할당
    if (!ptr) {
        Serial.println("PSRAM allocation failed!");
        return nullptr;
    }
    return ptr;
}

// 사용 예시
void setup() {
    // 8MB PSRAM 중 큰 버퍼 할당
    char* imageBuffer = (char*)allocatePSRAM(320 * 240 * 3);  // RGB 이미지용
    
    if (imageBuffer) {
        Serial.println("✅ PSRAM buffer allocated");
        // 사용 후 해제
        free(imageBuffer);
    }
}
```

### 3. 메모리 사용량 모니터링
```cpp
void printMemoryStatus() {
    Serial.println("=== Memory Status ===");
    Serial.printf("Free heap: %d bytes\n", ESP.getFreeHeap());
    Serial.printf("Free PSRAM: %d bytes\n", ESP.getFreePsram());
    Serial.printf("Heap size: %d bytes\n", ESP.getHeapSize());
    Serial.printf("PSRAM size: %d bytes\n", ESP.getPsramSize());
    Serial.printf("CPU frequency: %d MHz\n", ESP.getCpuFreqMHz());
    Serial.println("==================");
}

void loop() {
    // 주기적으로 메모리 상태 확인
    static unsigned long lastCheck = 0;
    if (millis() - lastCheck > 10000) {  // 10초마다
        printMemoryStatus();
        lastCheck = millis();
    }
}
```

---

## 🚨 에러 처리 방법

### 1. 리턴 코드 패턴
```cpp
// 에러 코드 정의 (HTTP 상태 코드와 비슷)
enum ErrorCode {
    ERR_OK = 0,
    ERR_INIT_FAILED = 1,
    ERR_CONNECTION_LOST = 2,
    ERR_TIMEOUT = 3,
    ERR_OUT_OF_MEMORY = 4,
    ERR_INVALID_PARAM = 5
};

// 함수에서 에러 코드 반환
ErrorCode initializeLLM() {
    if (!module_llm.begin(&Serial2)) {
        return ERR_INIT_FAILED;
    }
    
    if (!module_llm.checkConnection()) {
        return ERR_CONNECTION_LOST;
    }
    
    return ERR_OK;
}

// 호출부에서 에러 처리
void setup() {
    ErrorCode result = initializeLLM();
    
    switch(result) {
        case ERR_OK:
            Serial.println("✅ LLM initialized successfully");
            break;
        case ERR_INIT_FAILED:
            Serial.println("❌ LLM initialization failed");
            handleInitError();
            break;
        case ERR_CONNECTION_LOST:
            Serial.println("❌ LLM connection lost");
            handleConnectionError();
            break;
        default:
            Serial.printf("❌ Unknown error: %d\n", result);
            break;
    }
}
```

### 2. 예외 안전 프로그래밍
```cpp
// RAII 패턴 (Resource Acquisition Is Initialization)
class SafeFileHandler {
private:
    File file;
    
public:
    SafeFileHandler(const char* filename) {
        file = SPIFFS.open(filename, "r");
        if (!file) {
            Serial.println("Failed to open file");
        }
    }
    
    ~SafeFileHandler() {
        if (file) {
            file.close();  // 소멸자에서 자동으로 파일 닫기
            Serial.println("File closed safely");
        }
    }
    
    bool isValid() { return file; }
    String readLine() { return file.readStringUntil('\n'); }
};

// 사용 예시
void readConfigFile() {
    SafeFileHandler handler("/config.txt");
    
    if (handler.isValid()) {
        String line = handler.readLine();
        Serial.println("Config: " + line);
    }
    // 함수 종료 시 자동으로 파일이 닫힘
}
```

### 3. 와치독 타이머 활용
```cpp
#include <esp_task_wdt.h>

void setup() {
    // 와치독 타이머 설정 (10초)
    esp_task_wdt_init(10, true);
    esp_task_wdt_add(NULL);  // 현재 태스크 추가
}

void loop() {
    // 긴 작업 시작
    performLongTask();
    
    // 중간중간 와치독 리셋 (시스템이 살아있음을 알림)
    esp_task_wdt_reset();
    
    // 다음 작업
    performAnotherTask();
    esp_task_wdt_reset();
}

void performLongTask() {
    for (int i = 0; i < 1000000; i++) {
        // 무거운 작업
        doSomething();
        
        // 100번마다 와치독 리셋
        if (i % 100 == 0) {
            esp_task_wdt_reset();
        }
    }
}
```

---

## 🏗️ 코드 구조화 패턴

### 1. 모듈화 패턴
```cpp
// hardware_manager.h
class HardwareManager {
public:
    static bool initialize();
    static void update();
    static bool isButtonPressed(int buttonIndex);
    static void setLED(int index, uint32_t color);
};

// llm_manager.h  
class LLMManager {
private:
    static M5ModuleLLM module;
    static String workId;
    
public:
    static bool connect();
    static bool sendQuestion(String question, std::function<void(String)> callback);
    static void disconnect();
};

// ui_manager.h
class UIManager {
public:
    static void showWelcomeScreen();
    static void showQuestion(String question);
    static void showAnswer(String answer);
    static void showError(String message);
};

// main.cpp에서 사용
void setup() {
    HardwareManager::initialize();
    LLMManager::connect();
    UIManager::showWelcomeScreen();
}

void loop() {
    HardwareManager::update();
    
    if (HardwareManager::isButtonPressed(0)) {
        handleButtonPress();
    }
}
```

### 2. 설정 관리 패턴
```cpp
// config.h
struct AppConfig {
    // WiFi 설정
    String wifiSSID = "MyWiFi";
    String wifiPassword = "password";
    
    // LLM 설정
    int llmTimeout = 5000;
    String llmModel = "qwen2.5-0.5B-prefill-20e";
    
    // UI 설정
    int textSize = 2;
    uint32_t textColor = 0xFFFFFF;
    
    // 디버그 설정
    bool debugMode = true;
    int debugLevel = 2;
};

extern AppConfig config;

// config.cpp
AppConfig config;

void loadConfig() {
    // SPIFFS에서 설정 파일 읽기
    File file = SPIFFS.open("/config.json", "r");
    if (file) {
        String jsonString = file.readString();
        file.close();
        
        JsonDocument doc;
        deserializeJson(doc, jsonString);
        
        config.wifiSSID = doc["wifi"]["ssid"].as<String>();
        config.wifiPassword = doc["wifi"]["password"].as<String>();
        config.llmTimeout = doc["llm"]["timeout"];
        // ... 더 많은 설정
    }
}

void saveConfig() {
    JsonDocument doc;
    doc["wifi"]["ssid"] = config.wifiSSID;
    doc["wifi"]["password"] = config.wifiPassword;
    doc["llm"]["timeout"] = config.llmTimeout;
    
    File file = SPIFFS.open("/config.json", "w");
    if (file) {
        serializeJson(doc, file);
        file.close();
    }
}
```

### 3. 태스크 스케줄러 패턴
```cpp
// 간단한 태스크 스케줄러
struct Task {
    unsigned long interval;
    unsigned long lastRun;
    std::function<void()> callback;
    bool enabled;
};

class TaskScheduler {
private:
    static std::vector<Task> tasks;
    
public:
    static void addTask(unsigned long interval, std::function<void()> callback) {
        tasks.push_back({interval, 0, callback, true});
    }
    
    static void run() {
        unsigned long now = millis();
        
        for (auto& task : tasks) {
            if (task.enabled && (now - task.lastRun >= task.interval)) {
                task.callback();
                task.lastRun = now;
            }
        }
    }
};

// 사용 예시
void setup() {
    // 1초마다 센서 읽기
    TaskScheduler::addTask(1000, []() {
        readSensors();
    });
    
    // 5초마다 상태 표시
    TaskScheduler::addTask(5000, []() {
        updateStatusDisplay();
    });
    
    // 10초마다 메모리 체크
    TaskScheduler::addTask(10000, []() {
        printMemoryStatus();
    });
}

void loop() {
    TaskScheduler::run();
    delay(10);  // 약간의 CPU 휴식
}
```

---

**다음 파일**: `DEVELOPER_GUIDE_PART3.md`에서 하드웨어 제어와 API에 대해 계속 설명합니다! 🚀
