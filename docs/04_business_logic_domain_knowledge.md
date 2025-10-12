# 비즈니스 로직/도메인 지식 (Business Logic & Domain Knowledge)

## 개요

본 문서는 M5Stack Core3 + LLM Module 기반 오프라인 AI 어시스턴트 시스템의 비즈니스 로직, 도메인 특화 지식, 그리고 실제 운영에서 발생하는 다양한 시나리오들을 다룹니다.

## 1. 핵심 비즈니스 로직

### 1.1 음성 어시스턴트 워크플로우

#### 기본 대화 플로우
```mermaid
graph TD
    A[시스템 대기] --> B[웨이크워드 감지]
    B --> C[음성 녹음 시작]
    C --> D[ASR 처리]
    D --> E[텍스트 분석]
    E --> F[의도 파악]
    F --> G[응답 생성 LLM]
    G --> H[TTS 변환]
    H --> I[음성 출력]
    I --> A
    
    B -->|타임아웃| A
    D -->|인식 실패| J[재시도 요청]
    J --> C
```

#### 상태 관리 시스템
```cpp
enum AssistantState {
    IDLE,                // 대기 상태
    WAKE_WORD_DETECTED, // 웨이크워드 감지됨
    LISTENING,          // 음성 수신 중
    PROCESSING_ASR,     // 음성 인식 중
    PROCESSING_LLM,     // LLM 추론 중
    SPEAKING,           // 응답 출력 중
    ERROR_RECOVERY      // 오류 복구 중
};

class AssistantStateMachine {
private:
    AssistantState currentState;
    unsigned long stateStartTime;
    
public:
    void transitionTo(AssistantState newState) {
        Serial.printf("State: %s -> %s\n", 
                     getStateName(currentState).c_str(),
                     getStateName(newState).c_str());
        currentState = newState;
        stateStartTime = millis();
    }
    
    bool isTimeout(unsigned long maxDuration) {
        return (millis() - stateStartTime) > maxDuration;
    }
};
```

### 1.2 컨텍스트 관리

#### 대화 컨텍스트 유지
```cpp
class ConversationContext {
private:
    String currentTopic;
    std::vector<String> recentQueries;
    std::map<String, String> sessionVariables;
    
public:
    void addQuery(const String& query) {
        recentQueries.push_back(query);
        if (recentQueries.size() > 5) {  // 최근 5개만 유지
            recentQueries.erase(recentQueries.begin());
        }
    }
    
    String buildContextualPrompt(const String& newQuery) {
        String prompt = "이전 대화 내용:\n";
        for (const auto& query : recentQueries) {
            prompt += "- " + query + "\n";
        }
        prompt += "\n현재 질문: " + newQuery;
        return prompt;
    }
};
```

## 2. 도메인 특화 지식

### 2.1 오프라인 AI 어시스턴트 도메인

#### 핵심 가치 제안
1. **프라이버시 보호**: 모든 데이터는 로컬에서 처리
2. **네트워크 독립성**: 인터넷 연결 없이 동작
3. **실시간 응답**: 클라우드 지연 없는 즉시 응답
4. **에너지 효율**: 엣지 디바이스 최적화
5. **커스터마이징**: 개인화된 AI 어시스턴트

#### 적용 영역
```cpp
// 스마트 홈 제어
namespace SmartHome {
    struct DeviceControl {
        String deviceType;  // "light", "fan", "aircon"
        String action;      // "on", "off", "dim", "brighten"
        int intensity;      // 0-100
    };
    
    void processHomeCommand(const String& command) {
        // "거실 불을 켜줘" -> DeviceControl 파싱
        if (command.indexOf("불") != -1 && command.indexOf("켜") != -1) {
            // IoT 장치 제어 로직
        }
    }
}

// 산업 자동화
namespace Industrial {
    struct MachineStatus {
        float temperature;
        float pressure;
        bool isOperational;
        String lastMaintenance;
    };
    
    void checkMachineHealth() {
        // 센서 데이터 기반 기계 상태 진단
    }
}
```

### 2.2 자연어 처리 (NLP) 도메인 지식

#### 한국어 처리 특화
```cpp
class KoreanNLP {
public:
    // 한국어 의도 분류
    enum Intent {
        QUESTION,           // 질문
        COMMAND,           // 명령
        INFORMATION_REQUEST, // 정보 요청
        SMALL_TALK,        // 일상 대화
        DEVICE_CONTROL     // 기기 제어
    };
    
    Intent classifyIntent(const String& text) {
        if (text.indexOf("?") != -1 || text.indexOf("뭐") != -1) {
            return QUESTION;
        }
        if (text.indexOf("켜") != -1 || text.indexOf("꺼") != -1) {
            return DEVICE_CONTROL;
        }
        // 추가 분류 로직...
        return SMALL_TALK;
    }
    
    // 개체명 인식 (NER)
    struct Entity {
        String type;    // "PERSON", "LOCATION", "TIME", "DEVICE"
        String value;
        int startPos;
        int endPos;
    };
    
    std::vector<Entity> extractEntities(const String& text) {
        std::vector<Entity> entities;
        // 규칙 기반 개체명 추출
        // 예: "오늘 날씨" -> TIME: "오늘"
        return entities;
    }
};
```

### 2.3 음성 기술 도메인

#### 음성 품질 최적화
```cpp
class AudioQuality {
private:
    static const int SAMPLE_RATE = 16000;
    static const int CHANNELS = 1;
    static const int BIT_DEPTH = 16;
    
public:
    // 노이즈 감소
    void reduceNoise(int16_t* audioBuffer, size_t length) {
        // 단순 하이패스 필터
        for (size_t i = 1; i < length; i++) {
            audioBuffer[i] = (audioBuffer[i] + audioBuffer[i-1]) / 2;
        }
    }
    
    // 음성 활동 감지 (VAD)
    bool detectVoiceActivity(int16_t* buffer, size_t length) {
        long energy = 0;
        for (size_t i = 0; i < length; i++) {
            energy += abs(buffer[i]);
        }
        
        float avgEnergy = energy / (float)length;
        return avgEnergy > 1000;  // 임계값 조정 필요
    }
    
    // 음성 시작/끝 감지
    struct VoiceBoundary {
        int startSample;
        int endSample;
        bool isValid;
    };
    
    VoiceBoundary detectSpeechBoundary(int16_t* buffer, size_t length) {
        VoiceBoundary boundary = {0, 0, false};
        
        // 에너지 기반 음성 구간 감지
        int consecutiveSilence = 0;
        for (size_t i = 0; i < length; i++) {
            if (abs(buffer[i]) > 500) {
                if (!boundary.isValid) {
                    boundary.startSample = i;
                    boundary.isValid = true;
                }
                consecutiveSilence = 0;
            } else {
                consecutiveSilence++;
                if (consecutiveSilence > 8000 && boundary.isValid) {  // 0.5초 침묵
                    boundary.endSample = i - 8000;
                    break;
                }
            }
        }
        
        return boundary;
    }
};
```

## 3. 실세계 사용 시나리오

### 3.1 스마트 홈 시나리오

#### 시나리오 1: 일상 생활 제어
```cpp
class SmartHomeScenario {
public:
    void handleMorningRoutine(const String& command) {
        if (command.indexOf("아침") != -1 && command.indexOf("루틴") != -1) {
            // 아침 루틴: 커튼 열기, 조명 켜기, 뉴스 재생
            executeSequence({
                "curtain_open",
                "light_on_gradual",
                "news_briefing"
            });
        }
    }
    
    void handleEveningRoutine(const String& command) {
        if (command.indexOf("잠자리") != -1 || command.indexOf("취침") != -1) {
            // 취침 루틴: 조명 끄기, 온도 조절, 알람 설정
            executeSequence({
                "light_dim_off",
                "temperature_night_mode",
                "set_alarm_tomorrow"
            });
        }
    }
    
private:
    void executeSequence(std::vector<String> actions) {
        for (const auto& action : actions) {
            Serial.println("Executing: " + action);
            // 실제 IoT 장치 제어 로직
            delay(1000);  // 각 동작 간 간격
        }
    }
};
```

### 3.2 산업 현장 시나리오

#### 시나리오 2: 생산 라인 모니터링
```cpp
class IndustrialScenario {
private:
    struct ProductionMetrics {
        int unitsProduced;
        float efficiency;
        int errorCount;
        float temperature;
    };
    
public:
    void handleProductionQuery(const String& query) {
        if (query.indexOf("생산량") != -1) {
            ProductionMetrics metrics = getCurrentMetrics();
            String response = String("현재 생산량은 ") + 
                            String(metrics.unitsProduced) + 
                            String("개이며, 효율은 ") +
                            String(metrics.efficiency, 1) + 
                            String("%입니다.");
            
            // TTS로 응답
            module_llm.tts.inference(tts_work_id, response);
        }
        
        if (query.indexOf("온도") != -1 || query.indexOf("상태") != -1) {
            checkMachineStatus();
        }
    }
    
    void checkMachineStatus() {
        float temp = readTemperatureSensor();
        
        if (temp > 80.0) {
            String alert = "경고! 기계 온도가 " + String(temp, 1) + 
                          "도로 위험 수준입니다. 점검이 필요합니다.";
            module_llm.tts.inference(tts_work_id, alert);
            
            // 알람 LED 점등
            M5.Display.fillScreen(TFT_RED);
            
            // 로그 기록
            logAlert("HIGH_TEMPERATURE", temp);
        }
    }
};
```

### 3.3 교육 및 훈련 시나리오

#### 시나리오 3: 기술 교육 보조
```cpp
class EducationScenario {
private:
    std::map<String, String> technicalKnowledge = {
        {"esp32", "ESP32는 Wi-Fi와 Bluetooth를 내장한 마이크로컨트롤러입니다."},
        {"llm", "LLM은 대형 언어 모델로, 자연어를 이해하고 생성하는 AI입니다."},
        {"npu", "NPU는 신경망 처리 장치로, AI 연산을 가속화합니다."}
    };
    
public:
    void handleTechnicalQuestion(const String& question) {
        String keyword = extractTechnicalKeyword(question);
        
        if (technicalKnowledge.find(keyword) != technicalKnowledge.end()) {
            String answer = technicalKnowledge[keyword];
            module_llm.tts.inference(tts_work_id, answer);
            
            // 관련 이미지나 다이어그램 표시
            displayTechnicalDiagram(keyword);
        } else {
            // LLM에게 질문 전달
            String enhancedPrompt = "기술 교육 관점에서 다음 질문에 답해주세요: " + question;
            module_llm.llm.inferenceAndWaitResult(llm_work_id, enhancedPrompt,
                [](String& result) {
                    module_llm.tts.inference(tts_work_id, result);
                });
        }
    }
    
private:
    String extractTechnicalKeyword(const String& question) {
        String lowerQuestion = question;
        lowerQuestion.toLowerCase();
        
        for (const auto& pair : technicalKnowledge) {
            if (lowerQuestion.indexOf(pair.first) != -1) {
                return pair.first;
            }
        }
        return "";
    }
};
```

## 4. 오류 처리 및 복구 로직

### 4.1 음성 인식 오류 처리
```cpp
class ErrorRecovery {
public:
    enum ErrorType {
        ASR_TIMEOUT,
        ASR_LOW_CONFIDENCE,
        LLM_PROCESSING_ERROR,
        TTS_GENERATION_ERROR,
        HARDWARE_ERROR
    };
    
    void handleAsrError(ErrorType error) {
        switch (error) {
            case ASR_TIMEOUT:
                speakMessage("죄송합니다. 다시 한번 말씀해 주세요.");
                retryCount++;
                if (retryCount < 3) {
                    restartListening();
                } else {
                    enterErrorState();
                }
                break;
                
            case ASR_LOW_CONFIDENCE:
                speakMessage("잘 들리지 않았습니다. 좀 더 크게 말씀해 주세요.");
                adjustMicrophoneSensitivity();
                break;
        }
    }
    
private:
    int retryCount = 0;
    
    void speakMessage(const String& message) {
        module_llm.tts.inference(tts_work_id, message);
    }
    
    void adjustMicrophoneSensitivity() {
        // 마이크 게인 조정 로직
    }
};
```

### 4.2 시스템 건강성 모니터링
```cpp
class SystemHealthMonitor {
private:
    struct HealthMetrics {
        float cpuUsage;
        int freeMemory;
        int temperature;
        bool llmConnected;
        unsigned long uptime;
    };
    
public:
    void performHealthCheck() {
        HealthMetrics metrics = collectMetrics();
        
        // 메모리 부족 감지
        if (metrics.freeMemory < 50000) {  // 50KB 이하
            performMemoryCleanup();
        }
        
        // 온도 과열 감지
        if (metrics.temperature > 70) {
            reducePerformance();
            speakWarning("시스템 온도가 높습니다. 성능을 조정합니다.");
        }
        
        // LLM 연결 상태 확인
        if (!metrics.llmConnected) {
            attemptLlmReconnection();
        }
        
        // 정기적인 상태 보고
        if (millis() % 300000 == 0) {  // 5분마다
            reportSystemStatus(metrics);
        }
    }
    
private:
    void performMemoryCleanup() {
        // 불필요한 메모리 해제
        // 캐시 정리
    }
    
    void attemptLlmReconnection() {
        Serial.println("LLM 재연결 시도 중...");
        module_llm.sys.reset();
        delay(3000);
        
        if (module_llm.checkConnection()) {
            Serial.println("LLM 재연결 성공");
        } else {
            Serial.println("LLM 재연결 실패");
        }
    }
};
```

## 5. 성능 최적화 전략

### 5.1 응답 시간 최적화
```cpp
class PerformanceOptimizer {
public:
    // 예측적 모델 로딩
    void preloadFrequentModels() {
        // 자주 사용되는 모델을 미리 로드
        String commonModels[] = {"weather", "time", "calculator"};
        for (const auto& model : commonModels) {
            preloadModel(model);
        }
    }
    
    // 캐싱 전략
    class ResponseCache {
    private:
        std::map<String, String> cache;
        std::queue<String> lruQueue;
        const size_t maxCacheSize = 50;
        
    public:
        String get(const String& query) {
            if (cache.find(query) != cache.end()) {
                updateLRU(query);
                return cache[query];
            }
            return "";
        }
        
        void put(const String& query, const String& response) {
            if (cache.size() >= maxCacheSize) {
                evictLRU();
            }
            cache[query] = response;
            lruQueue.push(query);
        }
    };
    
private:
    ResponseCache responseCache;
};
```

### 5.2 전력 관리 최적화
```cpp
class PowerManagement {
public:
    void optimizePowerConsumption() {
        // 대기 시간에 CPU 주파수 낮추기
        if (currentState == IDLE) {
            setCpuFrequency(80);  // 80MHz로 낮춤
        } else if (currentState == PROCESSING_LLM) {
            setCpuFrequency(240); // 최대 성능으로
        }
        
        // 불필요한 주변장치 끄기
        if (!isListening) {
            M5.Mic.end();  // 마이크 비활성화
        }
        
        // 디스플레이 밝기 자동 조절
        adjustDisplayBrightness();
    }
    
private:
    void setCpuFrequency(int freq) {
        setCpuFrequencyMhz(freq);
    }
    
    void adjustDisplayBrightness() {
        // 주변 밝기에 따른 자동 조절
        int ambientLight = readLightSensor();
        int brightness = map(ambientLight, 0, 1000, 50, 255);
        M5.Display.setBrightness(brightness);
    }
};
```

---

**문서 버전**: 1.0  
**최종 수정**: 2025-10-12  
**작성자**: 개발팀
