# 코딩 컨벤션 (Coding Conventions)

## 개요

본 문서는 M5Stack Core3 + LLM Module 프로젝트의 일관된 코드 스타일과 품질을 보장하기 위한 코딩 규칙과 가이드라인을 정의합니다. 이 컨벤션은 ESP-IDF 스타일 가이드와 Arduino 코딩 관례를 기반으로 하며, 임베디드 시스템의 특성을 고려합니다.

## 1. 일반 원칙

### 1.1 핵심 원칙

1. **가독성**: 코드는 자명해야 하며, 다른 개발자가 쉽게 이해할 수 있어야 합니다
2. **일관성**: 프로젝트 전체에서 동일한 스타일을 유지합니다
3. **간결성**: 불필요한 복잡성을 피하고 명확하게 표현합니다
4. **안전성**: 메모리 누수, 버퍼 오버플로우 등을 방지합니다
5. **성능**: 임베디드 환경의 제약을 고려한 효율적인 코드를 작성합니다

### 1.2 언어별 적용

```cpp
// C++ (주 언어)
// - Arduino Framework 기반
// - ESP32-S3 하드웨어 제약 고려
// - 객체지향 프로그래밍 원칙 적용
```

## 2. 파일 구조 및 명명

### 2.1 파일 명명 규칙

#### 소스 파일
```
// C++ 소스 파일
main.cpp                    // 메인 애플리케이션
voice_assistant.cpp         // 음성 어시스턴트 클래스
llm_manager.cpp            // LLM 관리 클래스
audio_processor.cpp        // 오디오 처리 클래스

// 헤더 파일
voice_assistant.h          // 클래스 선언
config.h                   // 설정 정의
constants.h                // 상수 정의
utils.h                    // 유틸리티 함수
```

#### 디렉토리 구조
```
src/
├── main.cpp              // 메인 엔트리 포인트
├── core/                 // 핵심 시스템 클래스
│   ├── system_manager.cpp
│   ├── state_machine.cpp
│   └── error_handler.cpp
├── audio/                // 오디오 관련 모듈
│   ├── audio_processor.cpp
│   └── voice_detector.cpp
├── ai/                   // AI 모듈
│   ├── llm_manager.cpp
│   └── response_generator.cpp
└── utils/                // 유틸리티
    ├── logger.cpp
    └── helpers.cpp

include/
├── config.h              // 전역 설정
├── constants.h           // 상수 정의
└── version.h             // 버전 정보
```

### 2.2 네임스페이스 및 모듈 구조

```cpp
// 네임스페이스 사용
namespace M5Core3LLM {
    namespace Audio {
        class VoiceProcessor { /* ... */ };
        class SpeechSynthesizer { /* ... */ };
    }
    
    namespace AI {
        class LLMManager { /* ... */ };
        class ResponseGenerator { /* ... */ };
    }
    
    namespace Utils {
        class Logger { /* ... */ };
        String formatMessage(const String& msg);
    }
}

// 사용 예
using namespace M5Core3LLM;
Audio::VoiceProcessor processor;
```

## 3. 명명 규칙 (Naming Conventions)

### 3.1 변수 명명

#### 지역 변수
```cpp
// 카멜 케이스 사용
int sensorValue = 0;
String deviceName = "M5Core3";
float batteryVoltage = 3.7f;
bool isConnected = false;

// 약어 사용 지양 (명확성 우선)
int temperatureReading = 25;  // Good
int tempRd = 25;             // Avoid
```

#### 전역/정적 변수
```cpp
// 정적 변수는 s_ 접두사
static bool s_systemInitialized = false;
static int s_deviceCount = 0;
static String s_currentMode = "idle";

// 전역 상수는 대문자와 언더스코어
const int MAX_RETRY_COUNT = 3;
const float DEFAULT_VOLUME = 0.8f;
const String DEVICE_NAME = "M5Stack-Core3";
```

#### 멤버 변수
```cpp
class VoiceAssistant {
private:
    // 멤버 변수는 m_ 접두사
    bool m_isListening;
    int m_recognitionTimeout;
    String m_lastResponse;
    M5ModuleLLM* m_llmModule;
    
public:
    // 접근자 함수
    bool isListening() const { return m_isListening; }
    void setListening(bool listening) { m_isListening = listening; }
};
```

### 3.2 함수 명명

```cpp
// 동사로 시작하는 명확한 함수명
void initializeSystem();
bool connectToLLMModule();
String processVoiceInput(const String& input);
void updateDisplayStatus();

// Boolean 반환 함수는 is/has/can으로 시작
bool isSystemReady();
bool hasValidConnection();
bool canProcessAudio();

// 이벤트 핸들러는 on으로 시작
void onVoiceDetected();
void onLLMResponse(const String& response);
void onSystemError(int errorCode);
```

### 3.3 클래스 명명

```cpp
// 파스칼 케이스 (PascalCase)
class VoiceAssistant { };
class LLMManager { };
class AudioProcessor { };
class SystemStateManager { };

// 인터페이스는 I 접두사 (선택사항)
class IAudioProcessor {
public:
    virtual void processAudio() = 0;
    virtual ~IAudioProcessor() = default;
};
```

### 3.4 상수 및 열거형

```cpp
// 상수는 ALL_CAPS
const int UART_BAUD_RATE = 115200;
const float MAX_VOLUME_LEVEL = 1.0f;
const String DEFAULT_WAKE_WORD = "안녕";

// 열거형은 파스칼 케이스, 값은 ALL_CAPS
enum class SystemState {
    INITIALIZING,
    READY,
    LISTENING,
    PROCESSING,
    RESPONDING,
    ERROR
};

enum class LogLevel {
    DEBUG,
    INFO,
    WARNING,
    ERROR,
    CRITICAL
};
```

## 4. 코드 포매팅

### 4.1 들여쓰기 및 공백

```cpp
// 4칸 스페이스 사용 (탭 금지)
void setup() {
    M5.begin();
    
    if (initializeSystem()) {
        Serial.println("System initialized successfully");
    } else {
        Serial.println("System initialization failed");
    }
}

// 연산자 주변 공백
int result = (a + b) * c / d;
bool isValid = (value >= MIN_VALUE) && (value <= MAX_VALUE);

// 함수 호출 시 공백
processData(input, output, options);
```

### 4.2 중괄호 스타일

```cpp
// 함수 정의: 새 줄에 여는 중괄호
void functionName(int parameter)
{
    // 함수 내용
}

// 제어문: 같은 줄에 여는 중괄호
if (condition) {
    doSomething();
} else if (otherCondition) {
    doSomethingElse();
} else {
    doDefault();
}

// 클래스 정의: 새 줄에 여는 중괄고
class ClassName
{
private:
    int m_memberVariable;
    
public:
    void memberFunction();
};
```

### 4.3 줄 길이 및 줄바꿈

```cpp
// 최대 120자 (가독성 허용 범위 내)
void longFunctionName(int parameter1, String parameter2, 
                     bool parameter3, float parameter4)
{
    // 긴 함수 호출 시 줄바꿈
    result = someVeryLongFunctionName(parameter1, 
                                    parameter2, 
                                    parameter3);
}

// 긴 문자열
String longMessage = "이것은 매우 긴 메시지입니다. "
                    "여러 줄로 나누어서 작성하면 "
                    "가독성이 향상됩니다.";
```

## 5. 주석 작성 가이드

### 5.1 주석 스타일

```cpp
// 단일 줄 주석: // 사용
// 이것은 단일 줄 주석입니다

/*
 * 멀티 라인 주석: /* */ 사용
 * 복잡한 알고리즘이나 큰 블록에 사용
 */

/**
 * @brief 함수의 간단한 설명
 * @param input 입력 매개변수 설명
 * @param output 출력 매개변수 설명
 * @return 반환값 설명
 * @note 특별한 주의사항
 */
bool processData(const String& input, String& output);
```

### 5.2 주석 내용 가이드

```cpp
// ❌ 나쁜 주석 예제
int i = 0; // i를 0으로 초기화

// ✅ 좋은 주석 예제
int retryCount = 0; // LLM 연결 실패 시 재시도 횟수

/**
 * @brief 음성 입력을 텍스트로 변환
 * 
 * 마이크로부터 오디오 데이터를 받아 ASR을 통해 텍스트로 변환합니다.
 * 변환 실패 시 최대 3번까지 재시도합니다.
 * 
 * @param audioBuffer 16kHz, 16bit PCM 오디오 데이터
 * @param bufferSize 오디오 버퍼 크기 (바이트)
 * @return 변환된 텍스트, 실패 시 빈 문자열
 */
String convertSpeechToText(const int16_t* audioBuffer, size_t bufferSize);

// TODO: 다국어 지원 추가 필요
// FIXME: 메모리 누수 가능성 있음 - 버퍼 해제 확인
// HACK: 임시 해결책 - 향후 개선 필요
```

## 6. 클래스 설계 원칙

### 6.1 클래스 구조

```cpp
class VoiceAssistant
{
public:
    // 생성자/소멸자
    VoiceAssistant();
    explicit VoiceAssistant(M5ModuleLLM* llmModule);
    ~VoiceAssistant();
    
    // 복사 생성자 및 할당 연산자 (필요시)
    VoiceAssistant(const VoiceAssistant&) = delete;
    VoiceAssistant& operator=(const VoiceAssistant&) = delete;
    
    // 공개 인터페이스
    bool initialize();
    void startListening();
    void stopListening();
    
    // 접근자 함수
    bool isInitialized() const { return m_initialized; }
    SystemState getState() const { return m_currentState; }
    
private:
    // 멤버 변수
    bool m_initialized;
    SystemState m_currentState;
    M5ModuleLLM* m_llmModule;
    
    // 내부 헬퍼 함수
    void resetState();
    bool validateConfiguration();
};
```

### 6.2 RAII 원칙 적용

```cpp
// 자원 관리를 위한 RAII 패턴
class AudioBuffer
{
private:
    int16_t* m_buffer;
    size_t m_size;
    
public:
    explicit AudioBuffer(size_t size) 
        : m_size(size)
    {
        m_buffer = static_cast<int16_t*>(malloc(size * sizeof(int16_t)));
        if (!m_buffer) {
            throw std::bad_alloc();
        }
    }
    
    ~AudioBuffer() {
        free(m_buffer);
        m_buffer = nullptr;
    }
    
    // 복사 방지
    AudioBuffer(const AudioBuffer&) = delete;
    AudioBuffer& operator=(const AudioBuffer&) = delete;
    
    // 이동 생성자 (C++11)
    AudioBuffer(AudioBuffer&& other) noexcept
        : m_buffer(other.m_buffer), m_size(other.m_size)
    {
        other.m_buffer = nullptr;
        other.m_size = 0;
    }
    
    int16_t* data() { return m_buffer; }
    size_t size() const { return m_size; }
};
```

## 7. 오류 처리

### 7.1 오류 처리 패턴

```cpp
// 반환 코드 사용
enum class ErrorCode {
    SUCCESS = 0,
    INVALID_PARAMETER,
    CONNECTION_FAILED,
    TIMEOUT,
    OUT_OF_MEMORY
};

ErrorCode connectToLLM(const String& devicePort) {
    if (devicePort.isEmpty()) {
        return ErrorCode::INVALID_PARAMETER;
    }
    
    if (!module_llm.begin(&Serial2)) {
        return ErrorCode::CONNECTION_FAILED;
    }
    
    return ErrorCode::SUCCESS;
}

// 사용 예
ErrorCode result = connectToLLM("/dev/ttyUSB0");
if (result != ErrorCode::SUCCESS) {
    handleError(result);
    return;
}
```

### 7.2 방어적 프로그래밍

```cpp
/**
 * @brief 안전한 문자열 복사
 */
bool safeCopyString(char* dest, size_t destSize, const char* src) {
    // 매개변수 유효성 검사
    if (!dest || !src || destSize == 0) {
        return false;
    }
    
    // 버퍼 오버플로우 방지
    size_t srcLen = strlen(src);
    if (srcLen >= destSize) {
        srcLen = destSize - 1; // null terminator 공간 확보
    }
    
    memcpy(dest, src, srcLen);
    dest[srcLen] = '\0'; // null terminator 보장
    
    return true;
}

/**
 * @brief 안전한 포인터 역참조
 */
template<typename T>
bool safeAccess(const T* ptr, T& result) {
    if (!ptr) {
        return false;
    }
    
    result = *ptr;
    return true;
}
```

## 8. 메모리 관리

### 8.1 메모리 할당 가이드라인

```cpp
// 스택 메모리 우선 사용
void processAudio() {
    const size_t BUFFER_SIZE = 1024;
    int16_t audioBuffer[BUFFER_SIZE]; // 스택 할당 선호
    
    // 동적 할당이 필요한 경우
    if (requiresLargeBuffer) {
        AudioBuffer largeBuffer(LARGE_BUFFER_SIZE); // RAII 사용
        // 자동으로 해제됨
    }
}

// 전역 버퍼 사용 (임베디드 환경)
static int16_t g_audioWorkBuffer[2048]; // 전역 정적 버퍼

void processLargeAudio() {
    // 전역 버퍼 재사용으로 malloc/free 오버헤드 방지
    memset(g_audioWorkBuffer, 0, sizeof(g_audioWorkBuffer));
    // 처리...
}
```

### 8.2 PSRAM 활용

```cpp
/**
 * @brief 큰 데이터는 PSRAM 사용
 */
class LargeDataProcessor {
private:
    uint8_t* m_largeBuffer;
    
public:
    LargeDataProcessor() {
        // PSRAM에 할당
        m_largeBuffer = (uint8_t*)ps_malloc(LARGE_BUFFER_SIZE);
        if (!m_largeBuffer) {
            // fallback to regular heap
            m_largeBuffer = (uint8_t*)malloc(LARGE_BUFFER_SIZE);
        }
    }
    
    ~LargeDataProcessor() {
        free(m_largeBuffer);
    }
};
```

## 9. 성능 고려사항

### 9.1 임베디드 최적화

```cpp
// 인라인 함수 사용 (작고 자주 호출되는 함수)
inline float convertToVoltage(int adcValue) {
    return (adcValue * 3.3f) / 4096.0f;
}

// 컴파일 타임 상수 사용
constexpr int SAMPLE_RATE = 16000;
constexpr float VOLUME_SCALE = 1.0f / 255.0f;

// 루프 최적화
void processAudioSamples(int16_t* samples, size_t count) {
    // 지역 변수로 반복 계산 최소화
    const float scale = getVolumeScale();
    
    for (size_t i = 0; i < count; ++i) {
        samples[i] = static_cast<int16_t>(samples[i] * scale);
    }
}
```

### 9.2 문자열 처리 최적화

```cpp
// String 객체 재사용
class MessageFormatter {
private:
    String m_workBuffer; // 재사용 가능한 버퍼
    
public:
    String formatSystemMessage(const String& message) {
        m_workBuffer.clear();
        m_workBuffer.reserve(message.length() + 50); // 미리 할당
        
        m_workBuffer += "[SYSTEM] ";
        m_workBuffer += message;
        m_workBuffer += " [";
        m_workBuffer += millis();
        m_workBuffer += "]";
        
        return m_workBuffer;
    }
};

// 문자열 연결 최적화
String buildComplexMessage(const String& user, const String& msg) {
    // 미리 크기 예측하여 재할당 최소화
    String result;
    result.reserve(user.length() + msg.length() + 20);
    
    result += "User: ";
    result += user;
    result += ", Message: ";
    result += msg;
    
    return result;
}
```

## 10. 디버깅 및 로깅

### 10.1 로깅 매크로

```cpp
// 로그 레벨 정의
enum class LogLevel {
    DEBUG = 0,
    INFO,
    WARNING,
    ERROR
};

// 컴파일 타임 로그 레벨 제어
#ifndef LOG_LEVEL
#define LOG_LEVEL LogLevel::INFO
#endif

// 로깅 매크로
#define LOG_DEBUG(fmt, ...) \
    do { if (LogLevel::DEBUG >= LOG_LEVEL) \
         Serial.printf("[DEBUG] " fmt "\n", ##__VA_ARGS__); } while(0)

#define LOG_INFO(fmt, ...) \
    do { if (LogLevel::INFO >= LOG_LEVEL) \
         Serial.printf("[INFO] " fmt "\n", ##__VA_ARGS__); } while(0)

#define LOG_ERROR(fmt, ...) \
    do { if (LogLevel::ERROR >= LOG_LEVEL) \
         Serial.printf("[ERROR] " fmt "\n", ##__VA_ARGS__); } while(0)

// 사용 예
void connectToDevice() {
    LOG_INFO("Attempting to connect to LLM module...");
    
    if (module_llm.checkConnection()) {
        LOG_INFO("Successfully connected to LLM module");
    } else {
        LOG_ERROR("Failed to connect to LLM module");
    }
}
```

### 10.2 어서션 사용

```cpp
// 디버그 빌드에서만 활성화되는 어서션
#ifdef DEBUG
#define ASSERT(condition, message) \
    do { \
        if (!(condition)) { \
            Serial.printf("ASSERTION FAILED: %s at %s:%d\n", \
                         message, __FILE__, __LINE__); \
            while(1); /* 시스템 정지 */ \
        } \
    } while(0)
#else
#define ASSERT(condition, message) ((void)0)
#endif

// 사용 예
void processBuffer(const uint8_t* buffer, size_t size) {
    ASSERT(buffer != nullptr, "Buffer cannot be null");
    ASSERT(size > 0, "Buffer size must be positive");
    ASSERT(size <= MAX_BUFFER_SIZE, "Buffer too large");
    
    // 처리 로직...
}
```

## 11. 코드 리뷰 체크리스트

### 11.1 필수 검토 항목

- [ ] 명명 규칙 준수 (변수, 함수, 클래스)
- [ ] 적절한 주석 작성 (복잡한 로직, 공개 API)
- [ ] 메모리 관리 (할당/해제 균형)
- [ ] 오류 처리 (모든 실패 케이스 고려)
- [ ] 매개변수 유효성 검사
- [ ] 리소스 정리 (RAII 패턴 적용)
- [ ] 성능 고려사항 (불필요한 할당 방지)
- [ ] 스레드 안전성 (필요시)

### 11.2 스타일 검토 항목

- [ ] 들여쓰기 일관성 (4칸 스페이스)
- [ ] 중괄호 스타일 준수
- [ ] 줄 길이 (120자 이내)
- [ ] 공백 사용 (연산자, 키워드 주변)
- [ ] 파일 구조 (헤더 순서, 네임스페이스)

---

**문서 버전**: 1.0  
**최종 수정**: 2025-10-12  
**작성자**: 개발팀

**다음 단계**: [개발 프로세스 및 워크플로우](./08_development_process_workflow.md) 참조
