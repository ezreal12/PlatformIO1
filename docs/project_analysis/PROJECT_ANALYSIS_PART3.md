# M5Stack Core3 + LLM Module 프로젝트 상세 분석 - Part 3

## 문서 개요
- **작성일**: 2024-10-12
- **프로젝트**: M5Stack Core3 + LLM Module 기반 텍스트 어시스턴트
- **분석 범위**: 추가 API 모듈, M5Unified 라이브러리, 실제 구현 예제
- **이전 문서**: [Part 2 - M5ModuleLLM 라이브러리 구조](PROJECT_ANALYSIS_PART2.md)

---

## 1. 음성 관련 API 모듈 분석

### 1.1 ApiTts - 텍스트 음성 변환

#### 1.1.1 TTS 설정 구조체
```cpp
struct ApiTtsSetupConfig_t {
    String model = "single_speaker_english_fast";  // TTS 모델
    String response_format = "sys.pcm";            // 음성 출력 형식
    std::vector<String> input = {"tts.utf-8.stream"};  // 입력 형식
    bool enoutput = false;                         // 출력 활성화
    bool enaudio = true;                           // 오디오 재생 활성화
    bool enkws = true;                             // 키워드 웨이크 활성화
    std::map<String, String> extra_params;        // 추가 파라미터
};
```

#### 1.1.2 TTS API 메서드
```cpp
class ApiTts {
public:
    // TTS 초기화 및 작업 ID 반환
    String setup(ApiTtsSetupConfig_t config = ApiTtsSetupConfig_t(), 
                 String request_id = "tts_setup",
                 String language = "en_US");
    
    // TTS 종료
    String exit(String work_id, String request_id = "tts_exit");
    
    // 텍스트를 음성으로 변환
    int inference(String work_id, String input, 
                  uint32_t timeout = 0, 
                  String request_id = "tts_inference");
};
```

#### 1.1.3 TTS 사용 예제
```cpp
// TTS 초기화 및 음성 출력
void setupTTS() {
    ApiTtsSetupConfig_t config;
    config.model = "single_speaker_english_fast";
    config.language = "en_US";
    config.enaudio = true;
    
    String tts_work_id = module_llm.tts.setup(config, "tts_setup", "en_US");
    
    if (tts_work_id.length() > 0) {
        Serial.println("TTS initialized: " + tts_work_id);
        
        // 텍스트 음성 변환
        module_llm.tts.inference(tts_work_id, "Hello, this is a test message.");
    }
}
```

### 1.2 ApiAsr - 음성 텍스트 변환

#### 1.2.1 ASR 설정 구조체
```cpp
struct ApiAsrSetupConfig_t {
    String model = "sherpa-ncnn-streaming-zipformer-20M-2023-02-17";  // ASR 모델
    String response_format = "asr.utf-8.stream";   // 출력 형식
    std::vector<String> input = {"sys.pcm"};       // 입력 형식 (PCM 오디오)
    bool enoutput = true;                          // 출력 활성화
    bool enkws = true;                             // 키워드 웨이크 활성화
    float rule1 = 2.4;                             // 음성 인식 규칙 1
    float rule2 = 1.2;                             // 음성 인식 규칙 2
    float rule3 = 30.0;                            // 음성 인식 규칙 3
};
```

#### 1.2.2 ASR 규칙 파라미터 분석
| 파라미터 | 기본값 | 설명 | 용도 |
|----------|--------|------|------|
| `rule1` | 2.4 | 음성 구간 감지 임계값 | 음성 시작/끝 판단 |
| `rule2` | 1.2 | 신뢰도 임계값 | 인식 결과 필터링 |
| `rule3` | 30.0 | 최대 무음 지속 시간(초) | 타임아웃 설정 |

### 1.3 통합 음성 어시스턴트 구현

#### 1.3.1 전체 파이프라인
```cpp
class VoiceAssistantPipeline {
private:
    String audio_work_id;
    String kws_work_id;
    String asr_work_id; 
    String llm_work_id;
    String tts_work_id;
    
public:
    bool initialize() {
        // 1. 오디오 캡처 설정
        audio_work_id = module_llm.audio.setup();
        
        // 2. 키워드 웨이크 설정
        kws_work_id = module_llm.kws.setup();
        
        // 3. ASR 설정
        ApiAsrSetupConfig_t asr_config;
        asr_config.model = "sherpa-ncnn-streaming-zipformer-20M-2023-02-17";
        asr_work_id = module_llm.asr.setup(asr_config);
        
        // 4. LLM 설정
        ApiLlmSetupConfig_t llm_config;
        llm_config.model = "qwen2.5-0.5B-prefill-20e";
        llm_config.prompt = "You are a helpful voice assistant.";
        llm_work_id = module_llm.llm.setup(llm_config);
        
        // 5. TTS 설정
        ApiTtsSetupConfig_t tts_config;
        tts_config.model = "single_speaker_english_fast";
        tts_work_id = module_llm.tts.setup(tts_config);
        
        return (audio_work_id.length() > 0 && 
                kws_work_id.length() > 0 &&
                asr_work_id.length() > 0 && 
                llm_work_id.length() > 0 && 
                tts_work_id.length() > 0);
    }
    
    void processVoiceCommand(const String& audio_input) {
        // ASR: 음성 → 텍스트
        String text_result = processASR(audio_input);
        
        // LLM: 텍스트 → 응답 생성
        String llm_response = processLLM(text_result);
        
        // TTS: 텍스트 → 음성
        processTTS(llm_response);
    }
};
```

---

## 2. M5Unified 라이브러리 핵심 구조

### 2.1 M5Unified 클래스 개요

M5Unified는 모든 M5Stack 장치를 통합적으로 제어하는 고수준 API를 제공합니다.

#### 2.1.1 핀 명명 체계
```cpp
enum pin_name_t {
    // 내부 I2C
    in_i2c_scl, in_i2c_sda,
    
    // Port A (I2C 확장)
    port_a_pin1, port_a_scl = port_a_pin1, ex_i2c_scl = port_a_pin1,
    port_a_pin2, port_a_sda = port_a_pin2, ex_i2c_sda = port_a_pin2,
    
    // Port B (GPIO)
    port_b_pin1, port_b_in  = port_b_pin1,
    port_b_pin2, port_b_out = port_b_pin2,
    
    // Port C (UART - LLM Module 연결용)
    port_c_pin1, port_c_rxd = port_c_pin1,  // GPIO 18
    port_c_pin2, port_c_txd = port_c_pin2,  // GPIO 17
    
    // 기타 포트들...
    rgb_led, power_hold
};
```

### 2.2 M5Unified 설정 구조

#### 2.2.1 기본 설정 구조체
```cpp
struct config_t {
    uint32_t serial_baudrate = 0;        // 시리얼 통신 속도
    
    // 외부 스피커 설정
    union {
        struct {
            uint8_t module_display : 1;
            uint8_t module_rca : 1;
            uint8_t hat_spk : 1;
            uint8_t atomic_spk : 1;
            uint8_t hat_spk2 : 1;
        } external_speaker;
        uint8_t external_speaker_value = 0x00;
    };
};
```

### 2.3 주요 컴포넌트 클래스들

#### 2.3.1 포함된 유틸리티 클래스
- **RTC8563_Class**: 실시간 클록 제어
- **Power_Class**: 전원 관리 (AXP192, AXP2101, IP5306)
- **Speaker_Class**: 스피커 제어
- **Mic_Class**: 마이크 제어
- **Touch_Class**: 터치스크린 제어
- **Button_Class**: 물리 버튼 제어
- **IMU_Class**: 관성 측정 장치 제어
- **Log_Class**: 로깅 시스템

---

## 3. 실제 구현 예제 및 활용 사례

### 3.1 완전한 음성 어시스턴트 구현

#### 3.1.1 상태 기반 음성 어시스턴트
```cpp
#include <Arduino.h>
#include <M5Unified.h>
#include <M5ModuleLLM.h>

enum VoiceAssistantState {
    STATE_IDLE,           // 대기 상태
    STATE_LISTENING,      // 음성 수신 중
    STATE_PROCESSING,     // ASR/LLM 처리 중
    STATE_SPEAKING,       // TTS 출력 중
    STATE_ERROR          // 오류 상태
};

class AdvancedVoiceAssistant {
private:
    M5ModuleLLM module_llm;
    VoiceAssistantState current_state;
    
    struct WorkIds {
        String audio, kws, asr, llm, tts;
    } work_ids;
    
    unsigned long state_start_time;
    int error_count;
    
public:
    bool initialize() {
        // M5Stack 초기화
        auto cfg = M5.config();
        cfg.serial_baudrate = 115200;
        M5.begin(cfg);
        
        // 디스플레이 설정
        M5.Display.setTextSize(2);
        M5.Display.setTextColor(TFT_WHITE, TFT_BLACK);
        M5.Display.println("Voice Assistant Starting...");
        
        // LLM 모듈 연결
        int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);
        int txd = M5.getPin(m5::pin_name_t::port_c_txd);
        Serial2.begin(115200, SERIAL_8N1, rxd, txd);
        
        if (!module_llm.begin(&Serial2)) {
            displayError("Failed to connect to LLM module");
            return false;
        }
        
        // 각 모듈 초기화
        return initializeAllModules();
    }
    
    void update() {
        switch (current_state) {
            case STATE_IDLE:
                handleIdleState();
                break;
            case STATE_LISTENING:
                handleListeningState();
                break;
            case STATE_PROCESSING:
                handleProcessingState();
                break;
            case STATE_SPEAKING:
                handleSpeakingState();
                break;
            case STATE_ERROR:
                handleErrorState();
                break;
        }
        
        // 상태 타임아웃 체크
        checkStateTimeout();
    }
    
private:
    bool initializeAllModules() {
        M5.Display.println("Initializing modules...");
        
        // ASR 설정
        ApiAsrSetupConfig_t asr_config;
        asr_config.model = "sherpa-ncnn-streaming-zipformer-20M-2023-02-17";
        work_ids.asr = module_llm.asr.setup(asr_config, "asr_setup", "en_US");
        
        // LLM 설정  
        ApiLlmSetupConfig_t llm_config;
        llm_config.model = "qwen2.5-0.5B-prefill-20e";
        llm_config.prompt = "You are a helpful voice assistant. Keep responses brief.";
        llm_config.max_token_len = 100;
        work_ids.llm = module_llm.llm.setup(llm_config);
        
        // TTS 설정
        ApiTtsSetupConfig_t tts_config;
        tts_config.model = "single_speaker_english_fast";
        tts_config.enaudio = true;
        work_ids.tts = module_llm.tts.setup(tts_config, "tts_setup", "en_US");
        
        bool all_initialized = (work_ids.asr.length() > 0 && 
                               work_ids.llm.length() > 0 && 
                               work_ids.tts.length() > 0);
        
        if (all_initialized) {
            M5.Display.println("All modules ready!");
            setState(STATE_IDLE);
        } else {
            displayError("Module initialization failed");
        }
        
        return all_initialized;
    }
    
    void setState(VoiceAssistantState new_state) {
        current_state = new_state;
        state_start_time = millis();
        
        // 상태 변경 시 화면 업데이트
        updateStatusDisplay();
    }
    
    void updateStatusDisplay() {
        M5.Display.fillRect(0, 100, 320, 40, TFT_BLACK);
        M5.Display.setCursor(10, 110);
        
        switch (current_state) {
            case STATE_IDLE:
                M5.Display.setTextColor(TFT_GREEN);
                M5.Display.println("Ready - Press A to speak");
                break;
            case STATE_LISTENING:
                M5.Display.setTextColor(TFT_YELLOW);
                M5.Display.println("Listening...");
                break;
            case STATE_PROCESSING:
                M5.Display.setTextColor(TFT_BLUE);
                M5.Display.println("Processing...");
                break;
            case STATE_SPEAKING:
                M5.Display.setTextColor(TFT_MAGENTA);
                M5.Display.println("Speaking...");
                break;
            case STATE_ERROR:
                M5.Display.setTextColor(TFT_RED);
                M5.Display.println("Error - Press C to reset");
                break;
        }
    }
    
    void handleIdleState() {
        M5.update();
        
        // Button A 눌림 감지
        if (M5.BtnA.wasPressed()) {
            setState(STATE_LISTENING);
            startListening();
        }
    }
    
    void displayError(const String& message) {
        M5.Display.fillScreen(TFT_BLACK);
        M5.Display.setTextColor(TFT_RED);
        M5.Display.setCursor(10, 50);
        M5.Display.println("ERROR:");
        M5.Display.println(message);
        setState(STATE_ERROR);
    }
};
```

### 3.2 메모리 및 성능 최적화

#### 3.2.1 메모리 풀 구현
```cpp
class MemoryManager {
private:
    static const size_t POOL_SIZE = 10;
    static const size_t BUFFER_SIZE = 1024;
    
    struct Buffer {
        uint8_t data[BUFFER_SIZE];
        bool in_use;
    };
    
    Buffer buffer_pool[POOL_SIZE];
    
public:
    uint8_t* allocate() {
        for (int i = 0; i < POOL_SIZE; i++) {
            if (!buffer_pool[i].in_use) {
                buffer_pool[i].in_use = true;
                return buffer_pool[i].data;
            }
        }
        return nullptr;  // 풀이 가득 참
    }
    
    void deallocate(uint8_t* ptr) {
        for (int i = 0; i < POOL_SIZE; i++) {
            if (buffer_pool[i].data == ptr) {
                buffer_pool[i].in_use = false;
                break;
            }
        }
    }
    
    void printStats() {
        int used_count = 0;
        for (int i = 0; i < POOL_SIZE; i++) {
            if (buffer_pool[i].in_use) used_count++;
        }
        
        Serial.printf("Memory Pool: %d/%d buffers in use\n", used_count, POOL_SIZE);
    }
};
```

---

## 4. 고급 기능 및 확장 예제

### 4.1 다국어 지원 시스템
```cpp
class MultiLanguageSupport {
private:
    enum Language { EN_US, KO_KR, JA_JP, ZH_CN };
    Language current_language = EN_US;
    
    std::map<Language, String> tts_models = {
        {EN_US, "single_speaker_english_fast"},
        {KO_KR, "korean_female_voice"},
        {JA_JP, "japanese_female_voice"},
        {ZH_CN, "chinese_mandarin_voice"}
    };
    
public:
    bool switchLanguage(Language lang) {
        if (current_language == lang) return true;
        
        // 기존 TTS 작업 종료
        module_llm.tts.exit(current_tts_work_id);
        
        // 새 언어로 TTS 초기화
        ApiTtsSetupConfig_t config;
        config.model = tts_models[lang];
        
        String new_work_id = module_llm.tts.setup(config, "tts_setup", getLanguageCode(lang));
        
        if (new_work_id.length() > 0) {
            current_language = lang;
            current_tts_work_id = new_work_id;
            return true;
        }
        
        return false;
    }
};
```

### 4.2 오류 복구 및 재시도 메커니즘
```cpp
class ErrorRecoveryManager {
private:
    static const int MAX_RETRIES = 3;
    int retry_counts[5] = {0}; // 각 모듈별 재시도 카운트
    
public:
    bool handleModuleError(int module_id, const String& error_msg) {
        Serial.printf("Module %d error: %s\n", module_id, error_msg.c_str());
        
        if (retry_counts[module_id] < MAX_RETRIES) {
            retry_counts[module_id]++;
            
            // 지수 백오프로 재시도 대기
            int wait_time = pow(2, retry_counts[module_id]) * 1000;
            delay(wait_time);
            
            return reinitializeModule(module_id);
        } else {
            // 최대 재시도 횟수 도달 시 시스템 리셋
            Serial.println("Max retries reached, performing system reset");
            performSystemReset();
            return false;
        }
    }
    
private:
    bool reinitializeModule(int module_id) {
        switch (module_id) {
            case 0: return reinitializeASR();
            case 1: return reinitializeLLM();
            case 2: return reinitializeTTS();
            default: return false;
        }
    }
    
    void performSystemReset() {
        module_llm.sys.reset();
        delay(5000);
        ESP.restart();  // ESP32 재시작
    }
};
```

---

**다음 Part에서 계속**: M5Unified 상세 분석, 하드웨어 제어, 실제 배포 시나리오 등을 다룰 예정입니다.

---

**문서 버전**: 1.0  
**최종 수정**: 2024-10-12  
**작성자**: 개발팀  
**다음 문서**: [Part 4 - 하드웨어 제어 및 최적화](PROJECT_ANALYSIS_PART4.md)
