# 🚀 M5Stack Core3 + LLM Module 개발 가이드 - Part 3: 하드웨어 제어와 API

## 📖 목차
1. [M5Stack 하드웨어 제어](#m5stack-하드웨어-제어)
2. [LLM Module API 완전 가이드](#llm-module-api-완전-가이드)
3. [센서 데이터 처리](#센서-데이터-처리)
4. [실시간 통신 구현](#실시간-통신-구현)
5. [멀티태스킹과 동시성](#멀티태스킹과-동시성)

---

## 🎛️ M5Stack 하드웨어 제어

### 1. 디스플레이 제어
```cpp
#include <M5Unified.h>

void setupDisplay() {
    M5.begin();
    
    // 화면 기본 설정
    M5.Display.setRotation(1);          // 화면 회전 (0-3)
    M5.Display.setBrightness(128);      // 밝기 (0-255)
    M5.Display.fillScreen(TFT_BLACK);   // 화면 클리어
    
    // 텍스트 설정
    M5.Display.setTextSize(2);          // 텍스트 크기
    M5.Display.setTextColor(TFT_WHITE, TFT_BLACK);  // 전경/배경색
    M5.Display.setTextDatum(TL_DATUM);  // 텍스트 정렬 기준점
}

void drawUI() {
    // 화면 분할 레이아웃
    M5.Display.fillRect(0, 0, 320, 30, TFT_BLUE);     // 상단 바
    M5.Display.fillRect(0, 210, 320, 30, TFT_GRAY);   // 하단 바
    
    // 제목 표시
    M5.Display.setTextColor(TFT_WHITE);
    M5.Display.drawString("AI Assistant", 10, 5);
    
    // 시간 표시
    M5.Display.drawString("12:34", 260, 5);
    
    // 버튼 가이드
    M5.Display.setTextSize(1);
    M5.Display.drawString("A:Menu", 10, 220);
    M5.Display.drawString("B:Talk", 120, 220);
    M5.Display.drawString("C:Exit", 230, 220);
}

void displayMessage(String message, uint32_t color = TFT_WHITE) {
    // 메시지 영역 클리어
    M5.Display.fillRect(0, 40, 320, 160, TFT_BLACK);
    
    // 자동 줄바꿈 텍스트 표시
    M5.Display.setTextColor(color);
    M5.Display.setTextWrap(true);
    M5.Display.setCursor(10, 50);
    M5.Display.print(message);
}

void drawProgressBar(int percentage) {
    int barWidth = 280;
    int barHeight = 20;
    int x = 20, y = 180;
    
    // 배경
    M5.Display.drawRect(x, y, barWidth, barHeight, TFT_WHITE);
    
    // 진행률
    int fillWidth = (barWidth * percentage) / 100;
    M5.Display.fillRect(x + 1, y + 1, fillWidth, barHeight - 2, TFT_GREEN);
    
    // 텍스트
    M5.Display.setTextDatum(MC_DATUM);
    M5.Display.drawString(String(percentage) + "%", x + barWidth/2, y + barHeight/2);
}
```

### 2. 버튼 입력 처리
```cpp
enum ButtonState {
    BTN_IDLE,
    BTN_PRESSED,
    BTN_HELD,
    BTN_RELEASED
};

struct ButtonManager {
    ButtonState stateA = BTN_IDLE;
    ButtonState stateB = BTN_IDLE;
    ButtonState stateC = BTN_IDLE;
    
    unsigned long pressTimeA = 0;
    unsigned long pressTimeB = 0;
    unsigned long pressTimeC = 0;
    
    const unsigned long LONG_PRESS_TIME = 1000;  // 1초
};

ButtonManager buttons;

void updateButtons() {
    M5.update();
    
    // 버튼 A 처리
    if (M5.BtnA.wasPressed()) {
        buttons.stateA = BTN_PRESSED;
        buttons.pressTimeA = millis();
        onButtonPressed('A');
    } else if (M5.BtnA.wasReleased()) {
        buttons.stateA = BTN_RELEASED;
        unsigned long duration = millis() - buttons.pressTimeA;
        onButtonReleased('A', duration);
    } else if (M5.BtnA.isPressed()) {
        if (buttons.stateA != BTN_HELD) {
            unsigned long duration = millis() - buttons.pressTimeA;
            if (duration > buttons.LONG_PRESS_TIME) {
                buttons.stateA = BTN_HELD;
                onButtonHeld('A');
            }
        }
    } else {
        buttons.stateA = BTN_IDLE;
    }
    
    // 버튼 B, C도 동일한 방식으로 처리...
}

void onButtonPressed(char button) {
    Serial.printf("Button %c pressed\n", button);
    
    switch(button) {
        case 'A':
            showMenu();
            break;
        case 'B':
            startListening();
            break;
        case 'C':
            exitApp();
            break;
    }
}

void onButtonHeld(char button) {
    Serial.printf("Button %c held\n", button);
    
    switch(button) {
        case 'A':
            showAdvancedMenu();
            break;
        case 'B':
            startRecording();
            break;
        case 'C':
            powerOff();
            break;
    }
}
```

### 3. 오디오 제어
```cpp
#include <driver/i2s.h>

void setupAudio() {
    // 스피커 설정
    M5.Speaker.begin();
    M5.Speaker.setVolume(64);  // 볼륨 (0-255)
    
    // 마이크 설정
    M5.Mic.begin();
}

void playNotificationSound() {
    // 간단한 비프음
    M5.Speaker.tone(1000, 200);  // 1kHz, 200ms
    delay(250);
    M5.Speaker.tone(1500, 200);  // 1.5kHz, 200ms
}

void playMelody() {
    // 도레미파솔 멜로디
    int melody[] = {262, 294, 330, 349, 392};  // C D E F G
    int duration = 300;
    
    for (int i = 0; i < 5; i++) {
        M5.Speaker.tone(melody[i], duration);
        delay(duration + 50);
    }
}

void recordAudio(int durationMs) {
    Serial.println("Recording started...");
    
    // 16비트, 16kHz 샘플링
    const int sampleRate = 16000;
    const int bufferSize = 1024;
    int16_t audioBuffer[bufferSize];
    
    unsigned long startTime = millis();
    
    while (millis() - startTime < durationMs) {
        // 마이크에서 데이터 읽기
        size_t bytesRead = 0;
        M5.Mic.record(audioBuffer, bufferSize, &bytesRead, 100);
        
        if (bytesRead > 0) {
            // 여기서 오디오 데이터 처리
            processAudioData(audioBuffer, bytesRead / 2);
        }
    }
    
    Serial.println("Recording finished");
}
```

### 4. 센서 데이터 읽기
```cpp
#include <M5Unified.h>

struct SensorData {
    // IMU 데이터
    float accelX, accelY, accelZ;    // 가속도
    float gyroX, gyroY, gyroZ;       // 자이로스코프
    float temperature;               // 온도
    
    // 자력계 데이터
    float magX, magY, magZ;          // 자기장
    
    // 근접 센서
    uint16_t proximity;              // 근접도
    uint16_t ambient;                // 주변광
};

void readAllSensors(SensorData& data) {
    // IMU 데이터 읽기
    auto imu = M5.Imu.getImuData();
    data.accelX = imu.accel.x;
    data.accelY = imu.accel.y;
    data.accelZ = imu.accel.z;
    data.gyroX = imu.gyro.x;
    data.gyroY = imu.gyro.y;
    data.gyroZ = imu.gyro.z;
    data.temperature = imu.temp;
    
    // 자력계 데이터 읽기 (I2C 통신)
    // BMM150 센서 주소: 0x10
    Wire.beginTransmission(0x10);
    // ... 자력계 데이터 읽기 구현
    
    // 근접 센서 데이터 읽기 (I2C 통신)
    // LTR-553ALS-WA 센서 주소: 0x23
    Wire.beginTransmission(0x23);
    // ... 근접 센서 데이터 읽기 구현
}

void displaySensorData(const SensorData& data) {
    M5.Display.fillScreen(TFT_BLACK);
    M5.Display.setTextSize(1);
    M5.Display.setTextColor(TFT_WHITE);
    
    int y = 10;
    M5.Display.setCursor(10, y); y += 20;
    M5.Display.printf("Accel: X:%.2f Y:%.2f Z:%.2f", data.accelX, data.accelY, data.accelZ);
    
    M5.Display.setCursor(10, y); y += 20;
    M5.Display.printf("Gyro:  X:%.2f Y:%.2f Z:%.2f", data.gyroX, data.gyroY, data.gyroZ);
    
    M5.Display.setCursor(10, y); y += 20;
    M5.Display.printf("Temp: %.1f°C", data.temperature);
    
    M5.Display.setCursor(10, y); y += 20;
    M5.Display.printf("Proximity: %d", data.proximity);
    
    M5.Display.setCursor(10, y); y += 20;
    M5.Display.printf("Ambient: %d", data.ambient);
}
```

---

## 🤖 LLM Module API 완전 가이드

### 1. 기본 연결 및 초기화
```cpp
#include <M5ModuleLLM.h>

M5ModuleLLM llm;
String workId;

bool initializeLLM() {
    // UART 연결 설정 (Core3의 Port C 사용)
    int rxPin = M5.getPin(m5::pin_name_t::port_c_rxd);  // GPIO 18
    int txPin = M5.getPin(m5::pin_name_t::port_c_txd);  // GPIO 17
    
    Serial2.begin(115200, SERIAL_8N1, rxPin, txPin);
    
    // LLM 모듈 초기화
    llm.begin(&Serial2);
    
    // 연결 확인 (최대 10초 대기)
    int retryCount = 0;
    while (!llm.checkConnection() && retryCount < 10) {
        Serial.printf("LLM connection attempt %d/10...\n", retryCount + 1);
        delay(1000);
        retryCount++;
    }
    
    if (!llm.checkConnection()) {
        Serial.println("❌ LLM connection failed");
        return false;
    }
    
    // 시스템 리셋
    Serial.println("Resetting LLM system...");
    llm.sys.reset();
    delay(3000);  // 리셋 완료 대기
    
    // LLM 작업 설정
    ApiLlmSetupConfig_t config;
    config.model = "qwen2.5-0.5B-prefill-20e";
    config.prompt = "You are a helpful AI assistant.";
    config.max_token_len = 150;
    config.response_format = "llm.utf-8.stream";
    
    workId = llm.llm.setup(config);
    
    if (workId.length() == 0) {
        Serial.println("❌ LLM setup failed");
        return false;
    }
    
    Serial.println("✅ LLM initialized successfully");
    Serial.println("Work ID: " + workId);
    return true;
}
```

### 2. 다양한 AI 기능 활용

#### Text-to-Speech (TTS)
```cpp
String ttsWorkId;

bool setupTTS() {
    ApiTtsSetupConfig_t config;
    config.model = "melotts";
    config.voice = "female";
    config.speed = 1.0;
    config.response_format = "tts.pcm";
    
    ttsWorkId = llm.tts.setup(config);
    return !ttsWorkId.isEmpty();
}

void speakText(String text) {
    if (ttsWorkId.isEmpty()) {
        Serial.println("TTS not initialized");
        return;
    }
    
    Serial.println("Speaking: " + text);
    
    int result = llm.tts.inference(ttsWorkId, text);
    if (result == MODULE_LLM_OK) {
        // TTS 음성 데이터를 스피커로 출력
        // (실제 구현은 PCM 데이터를 I2S로 재생)
        playTTSResponse();
    } else {
        Serial.printf("TTS failed with error: %d\n", result);
    }
}
```

#### Speech-to-Text (ASR)
```cpp
String asrWorkId;

bool setupASR() {
    ApiAsrSetupConfig_t config;
    config.model = "whisper";
    config.language = "auto";
    config.response_format = "asr.utf-8";
    
    asrWorkId = llm.asr.setup(config);
    return !asrWorkId.isEmpty();
}

void processVoiceInput() {
    // 마이크에서 오디오 녹음
    const int recordTime = 5000;  // 5초 녹음
    recordAudioForASR(recordTime);
    
    // ASR로 음성을 텍스트로 변환
    String audioData = getRecordedAudio();  // 녹음된 오디오 데이터
    
    int result = llm.asr.inference(asrWorkId, audioData);
    if (result == MODULE_LLM_OK) {
        // 결과는 비동기로 도착
        checkASRResult();
    }
}

void checkASRResult() {
    // 메시지 큐에서 ASR 결과 확인
    auto messages = llm.msg.getResponseMsgList();
    
    for (const auto& msg : messages) {
        if (msg.work_id == asrWorkId && msg.object == "asr.utf-8") {
            String recognizedText = msg.data.delta;
            Serial.println("Recognized: " + recognizedText);
            
            // 인식된 텍스트를 LLM으로 전송
            sendToLLM(recognizedText);
            break;
        }
    }
}
```

#### Keyword Spotting (KWS)
```cpp
String kwsWorkId;

bool setupKWS() {
    ApiKwsSetupConfig_t config;
    config.model = "keyword_spotting";
    config.keywords = "hello,assistant,wake up";
    config.threshold = 0.8;
    
    kwsWorkId = llm.kws.setup(config);
    return !kwsWorkId.isEmpty();
}

void startKeywordListening() {
    // 백그라운드에서 지속적으로 키워드 감지
    llm.kws.startListening(kwsWorkId);
    
    Serial.println("Listening for keywords...");
}

void checkKeywordDetection() {
    auto messages = llm.msg.getResponseMsgList();
    
    for (const auto& msg : messages) {
        if (msg.work_id == kwsWorkId && msg.object == "kws.detected") {
            String keyword = msg.data.delta;
            Serial.println("Keyword detected: " + keyword);
            
            // 키워드가 감지되면 음성 인식 시작
            processVoiceInput();
            break;
        }
    }
}
```

### 3. 고급 LLM 기능

#### 컨텍스트 관리
```cpp
class ConversationManager {
private:
    std::vector<String> conversationHistory;
    const int MAX_HISTORY = 10;
    
public:
    void addMessage(String role, String content) {
        String message = role + ": " + content;
        conversationHistory.push_back(message);
        
        // 히스토리가 너무 길면 오래된 것 제거
        if (conversationHistory.size() > MAX_HISTORY) {
            conversationHistory.erase(conversationHistory.begin());
        }
    }
    
    String getContextPrompt() {
        String context = "Previous conversation:\n";
        for (const auto& msg : conversationHistory) {
            context += msg + "\n";
        }
        return context;
    }
    
    void clear() {
        conversationHistory.clear();
    }
};

ConversationManager conversation;

void sendContextualQuestion(String question) {
    // 이전 대화 맥락을 포함한 프롬프트 생성
    String contextPrompt = conversation.getContextPrompt();
    String fullPrompt = contextPrompt + "User: " + question + "\nAssistant: ";
    
    conversation.addMessage("User", question);
    
    llm.llm.inferenceAndWaitResult(workId, fullPrompt.c_str(), 
        [](String& result) {
            conversation.addMessage("Assistant", result);
            displayMessage("AI: " + result, TFT_CYAN);
            
            // TTS로 음성 출력
            speakText(result);
        }
    );
}
```

#### 스트리밍 응답 처리
```cpp
String currentResponse = "";
unsigned long lastResponseTime = 0;

void sendStreamingQuestion(String question) {
    currentResponse = "";
    lastResponseTime = millis();
    
    // 스트리밍 모드로 추론 시작
    int result = llm.llm.inference(workId, question.c_str());
    
    if (result == MODULE_LLM_OK) {
        displayMessage("AI: ", TFT_CYAN);
        displayMessage("Thinking...", TFT_YELLOW);
    }
}

void updateStreamingResponse() {
    auto messages = llm.msg.getResponseMsgList();
    
    for (const auto& msg : messages) {
        if (msg.work_id == workId && msg.object == "llm.utf-8.stream") {
            if (!msg.data.finish) {
                // 스트리밍 중간 결과
                currentResponse += msg.data.delta;
                displayMessage("AI: " + currentResponse, TFT_CYAN);
                lastResponseTime = millis();
            } else {
                // 최종 결과
                Serial.println("Final response: " + currentResponse);
                speakText(currentResponse);
            }
        }
    }
    
    // 타임아웃 체크 (5초)
    if (millis() - lastResponseTime > 5000 && !currentResponse.isEmpty()) {
        Serial.println("Response timeout");
        displayMessage("AI: " + currentResponse + "\n(Response timeout)", TFT_RED);
    }
}
```

---

## 📡 실시간 통신 구현

### 1. WiFi 연결 관리
```cpp
#include <WiFi.h>
#include <WebServer.h>

class WiFiManager {
private:
    WebServer server;
    bool isConnected = false;
    String currentSSID = "";
    
public:
    WiFiManager() : server(80) {}
    
    bool connect(String ssid, String password) {
        Serial.println("Connecting to WiFi: " + ssid);
        displayMessage("Connecting to WiFi...", TFT_YELLOW);
        drawProgressBar(0);
        
        WiFi.begin(ssid.c_str(), password.c_str());
        
        int attempts = 0;
        while (WiFi.status() != WL_CONNECTED && attempts < 20) {
            delay(500);
            attempts++;
            drawProgressBar(attempts * 5);
            Serial.print(".");
        }
        
        if (WiFi.status() == WL_CONNECTED) {
            isConnected = true;
            currentSSID = ssid;
            Serial.println("\n✅ WiFi connected!");
            Serial.println("IP address: " + WiFi.localIP().toString());
            displayMessage("WiFi Connected!\nIP: " + WiFi.localIP().toString(), TFT_GREEN);
            return true;
        } else {
            Serial.println("\n❌ WiFi connection failed");
            displayMessage("WiFi connection failed", TFT_RED);
            return false;
        }
    }
    
    void startWebServer() {
        server.on("/", [this]() {
            handleRoot();
        });
        
        server.on("/api/question", HTTP_POST, [this]() {
            handleAPIQuestion();
        });
        
        server.on("/api/status", HTTP_GET, [this]() {
            handleStatusAPI();
        });
        
        server.begin();
        Serial.println("Web server started on port 80");
    }
    
private:
    void handleRoot() {
        String html = R"(
        <!DOCTYPE html>
        <html>
        <head><title>M5Stack AI Assistant</title></head>
        <body>
            <h1>AI Assistant Control Panel</h1>
            <form id='questionForm'>
                <input type='text' id='question' placeholder='Ask a question...'>
                <button type='submit'>Send</button>
            </form>
            <div id='response'></div>
            <script>
                document.getElementById('questionForm').onsubmit = function(e) {
                    e.preventDefault();
                    let question = document.getElementById('question').value;
                    fetch('/api/question', {
                        method: 'POST',
                        body: question
                    }).then(r => r.text()).then(data => {
                        document.getElementById('response').innerHTML = data;
                    });
                };
            </script>
        </body>
        </html>
        )";
        server.send(200, "text/html", html);
    }
    
    void handleAPIQuestion() {
        String question = server.arg("plain");
        Serial.println("Web API question: " + question);
        
        // 전역 LLM 인스턴스로 질문 전송
        sendWebQuestion(question);
        
        server.send(200, "text/plain", "Question received: " + question);
    }
    
    void handleStatusAPI() {
        JsonDocument doc;
        doc["wifi_connected"] = isConnected;
        doc["ssid"] = currentSSID;
        doc["ip"] = WiFi.localIP().toString();
        doc["free_heap"] = ESP.getFreeHeap();
        doc["uptime"] = millis();
        
        String response;
        serializeJson(doc, response);
        server.send(200, "application/json", response);
    }
};

WiFiManager wifiMgr;
```

### 2. MQTT 통신
```cpp
#include <PubSubClient.h>

class MQTTManager {
private:
    WiFiClient wifiClient;
    PubSubClient mqtt;
    String deviceId;
    
public:
    MQTTManager() : mqtt(wifiClient) {
        deviceId = "m5stack-" + String((uint32_t)ESP.getEfuseMac(), HEX);
    }
    
    bool connect(String broker, int port, String username = "", String password = "") {
        mqtt.setServer(broker.c_str(), port);
        mqtt.setCallback([this](char* topic, byte* payload, unsigned int length) {
            handleMessage(topic, payload, length);
        });
        
        String clientId = "M5Stack-" + deviceId;
        
        bool connected;
        if (username.length() > 0) {
            connected = mqtt.connect(clientId.c_str(), username.c_str(), password.c_str());
        } else {
            connected = mqtt.connect(clientId.c_str());
        }
        
        if (connected) {
            Serial.println("✅ MQTT connected");
            
            // 구독할 토픽들
            mqtt.subscribe(("devices/" + deviceId + "/command").c_str());
            mqtt.subscribe(("devices/" + deviceId + "/question").c_str());
            
            // 연결 상태 알림
            publishStatus("online");
            
        } else {
            Serial.printf("❌ MQTT connection failed, state: %d\n", mqtt.state());
        }
        
        return connected;
    }
    
    void publishResponse(String question, String response) {
        JsonDocument doc;
        doc["device_id"] = deviceId;
        doc["timestamp"] = millis();
        doc["question"] = question;
        doc["response"] = response;
        
        String payload;
        serializeJson(doc, payload);
        
        String topic = "devices/" + deviceId + "/response";
        mqtt.publish(topic.c_str(), payload.c_str());
    }
    
    void publishSensorData(const SensorData& data) {
        JsonDocument doc;
        doc["device_id"] = deviceId;
        doc["timestamp"] = millis();
        doc["sensors"]["accel"]["x"] = data.accelX;
        doc["sensors"]["accel"]["y"] = data.accelY;
        doc["sensors"]["accel"]["z"] = data.accelZ;
        doc["sensors"]["temp"] = data.temperature;
        doc["sensors"]["proximity"] = data.proximity;
        
        String payload;
        serializeJson(doc, payload);
        
        String topic = "devices/" + deviceId + "/sensors";
        mqtt.publish(topic.c_str(), payload.c_str());
    }
    
    void loop() {
        if (!mqtt.connected()) {
            // 재연결 시도
            Serial.println("MQTT disconnected, reconnecting...");
            // reconnect logic...
        }
        mqtt.loop();
    }
    
private:
    void handleMessage(char* topic, byte* payload, unsigned int length) {
        String message;
        for (int i = 0; i < length; i++) {
            message += (char)payload[i];
        }
        
        Serial.printf("MQTT message [%s]: %s\n", topic, message.c_str());
        
        String topicStr = String(topic);
        if (topicStr.endsWith("/question")) {
            // 원격에서 질문 받음
            handleRemoteQuestion(message);
        } else if (topicStr.endsWith("/command")) {
            // 원격 명령 실행
            handleRemoteCommand(message);
        }
    }
    
    void handleRemoteQuestion(String question) {
        displayMessage("Remote Q: " + question, TFT_MAGENTA);
        
        // LLM으로 질문 전송하고 결과를 MQTT로 발행
        sendLLMQuestion(question, [this, question](String response) {
            publishResponse(question, response);
            displayMessage("AI: " + response, TFT_CYAN);
        });
    }
    
    void publishStatus(String status) {
        JsonDocument doc;
        doc["device_id"] = deviceId;
        doc["status"] = status;
        doc["timestamp"] = millis();
        doc["ip"] = WiFi.localIP().toString();
        
        String payload;
        serializeJson(doc, payload);
        
        String topic = "devices/" + deviceId + "/status";
        mqtt.publish(topic.c_str(), payload.c_str());
    }
};

MQTTManager mqttMgr;
```

---

**다음 파일**: `DEVELOPER_GUIDE_PART4.md`에서 고급 기능과 최적화에 대해 계속 설명합니다! 🚀
