# 🚀 M5Stack Core3 + LLM Module 개발 가이드 - Part 4: 고급 기능과 최적화

## 📖 목차
1. [전원 관리와 절전 모드](#전원-관리와-절전-모드)
2. [성능 최적화](#성능-최적화)
3. [커스텀 기능 개발](#커스텀-기능-개발)
4. [배포와 OTA 업데이트](#배포와-ota-업데이트)
5. [문제 해결과 디버깅](#문제-해결과-디버깅)

---

## 🔋 전원 관리와 절전 모드

### 1. ESP32-S3 절전 모드
```cpp
#include "esp_sleep.h"
#include "esp_pm.h"

enum PowerMode {
    POWER_HIGH_PERFORMANCE,
    POWER_BALANCED,
    POWER_LOW_POWER,
    POWER_DEEP_SLEEP
};

class PowerManager {
private:
    PowerMode currentMode = POWER_BALANCED;
    
public:
    void setPowerMode(PowerMode mode) {
        switch(mode) {
            case POWER_HIGH_PERFORMANCE:
                setCpuFrequency(240);  // 240MHz
                disableAutoLightSleep();
                break;
                
            case POWER_BALANCED:
                setCpuFrequency(160);  // 160MHz
                enableAutoLightSleep();
                break;
                
            case POWER_LOW_POWER:
                setCpuFrequency(80);   // 80MHz
                enableAutoLightSleep();
                reducePeripheralPower();
                break;
                
            case POWER_DEEP_SLEEP:
                prepareDeepSleep();
                break;
        }
        currentMode = mode;
    }
    
    void enableAutoLightSleep() {
        esp_pm_config_esp32s3_t pm_config = {
            .max_freq_mhz = 160,
            .min_freq_mhz = 10,
            .light_sleep_enable = true
        };
        esp_pm_configure(&pm_config);
    }
    
    void enterDeepSleep(uint64_t sleepTimeUs) {
        Serial.println("Entering deep sleep...");
        
        // 디스플레이 끄기
        M5.Display.sleep();
        
        // WiFi/Bluetooth 끄기
        WiFi.disconnect();
        WiFi.mode(WIFI_OFF);
        
        // 웨이크업 소스 설정
        esp_sleep_enable_timer_wakeup(sleepTimeUs);
        esp_sleep_enable_ext0_wakeup(GPIO_NUM_39, 0);  // 버튼 A
        
        // 깊은 잠들기 모드 진입
        esp_deep_sleep_start();
    }
    
    void handleWakeup() {
        esp_sleep_wakeup_cause_t wakeup_reason = esp_sleep_get_wakeup_cause();
        
        switch(wakeup_reason) {
            case ESP_SLEEP_WAKEUP_EXT0:
                Serial.println("Wakeup by button");
                break;
            case ESP_SLEEP_WAKEUP_TIMER:
                Serial.println("Wakeup by timer");
                break;
            case ESP_SLEEP_WAKEUP_UNDEFINED:
            default:
                Serial.println("Normal startup");
                break;
        }
    }
};

PowerManager powerMgr;
```

### 2. 배터리 모니터링
```cpp
class BatteryMonitor {
private:
    float lastVoltage = 0;
    int lastPercentage = 0;
    
public:
    float getVoltage() {
        // AXP2101 PMU에서 배터리 전압 읽기
        return M5.Power.getBatteryVoltage() / 1000.0;  // mV to V
    }
    
    int getPercentage() {
        float voltage = getVoltage();
        
        // 리튬 배터리 전압-용량 곡선 (근사치)
        if (voltage >= 4.1) return 100;
        if (voltage >= 3.9) return 80;
        if (voltage >= 3.7) return 60;
        if (voltage >= 3.5) return 40;
        if (voltage >= 3.3) return 20;
        return 0;
    }
    
    bool isCharging() {
        return M5.Power.isCharging();
    }
    
    void displayBatteryStatus() {
        float voltage = getVoltage();
        int percentage = getPercentage();
        bool charging = isCharging();
        
        // 배터리 아이콘 그리기
        int x = 270, y = 5;
        M5.Display.drawRect(x, y, 30, 15, TFT_WHITE);
        M5.Display.fillRect(x + 30, y + 4, 3, 7, TFT_WHITE);
        
        // 배터리 레벨 표시
        int fillWidth = (26 * percentage) / 100;
        uint32_t color = (percentage > 20) ? TFT_GREEN : TFT_RED;
        M5.Display.fillRect(x + 2, y + 2, fillWidth, 11, color);
        
        // 충전 표시
        if (charging) {
            M5.Display.drawLine(x + 10, y + 3, x + 20, y + 12, TFT_YELLOW);
            M5.Display.drawLine(x + 15, y + 3, x + 25, y + 12, TFT_YELLOW);
        }
        
        // 수치 표시
        M5.Display.setTextColor(TFT_WHITE);
        M5.Display.setTextSize(1);
        M5.Display.setCursor(x - 40, y + 5);
        M5.Display.printf("%.1fV", voltage);
    }
    
    bool needsPowerSaving() {
        return getPercentage() < 20 && !isCharging();
    }
};

BatteryMonitor battery;
```

---

## ⚡ 성능 최적화

### 1. 메모리 최적화
```cpp
// 문자열 최적화
class StringPool {
private:
    static const int POOL_SIZE = 10;
    String pool[POOL_SIZE];
    bool used[POOL_SIZE] = {false};
    
public:
    String* allocate(const String& str) {
        for (int i = 0; i < POOL_SIZE; i++) {
            if (!used[i]) {
                pool[i] = str;
                used[i] = true;
                return &pool[i];
            }
        }
        return nullptr;  // 풀이 가득참
    }
    
    void deallocate(String* str) {
        for (int i = 0; i < POOL_SIZE; i++) {
            if (&pool[i] == str) {
                used[i] = false;
                pool[i] = "";
                break;
            }
        }
    }
};

// PSRAM 활용
void* allocateLargeBuffer(size_t size) {
    void* buffer = heap_caps_malloc(size, MALLOC_CAP_SPIRAM);
    if (!buffer) {
        Serial.println("PSRAM allocation failed");
        return malloc(size);  // 일반 RAM으로 fallback
    }
    return buffer;
}
```

### 2. 렌더링 최적화
```cpp
class DisplayBuffer {
private:
    uint16_t* frameBuffer;
    bool isDirty = false;
    
public:
    DisplayBuffer() {
        // PSRAM에 프레임버퍼 할당
        frameBuffer = (uint16_t*)ps_malloc(320 * 240 * 2);
    }
    
    void beginDraw() {
        // 프레임버퍼에 그리기 시작
        M5.Display.setAddrWindow(0, 0, 320, 240);
    }
    
    void endDraw() {
        if (isDirty) {
            // 한 번에 전체 화면 업데이트
            M5.Display.pushPixels(frameBuffer, 320 * 240);
            isDirty = false;
        }
    }
    
    void setPixel(int x, int y, uint16_t color) {
        if (x >= 0 && x < 320 && y >= 0 && y < 240) {
            frameBuffer[y * 320 + x] = color;
            isDirty = true;
        }
    }
};
```

### 3. 태스크 분산 처리
```cpp
#include "freertos/FreeRTOS.h"
#include "freertos/task.h"

void sensorTask(void* parameter) {
    while (true) {
        SensorData data;
        readAllSensors(data);
        
        // 센서 데이터를 큐에 저장
        xQueueSend(sensorQueue, &data, 0);
        
        vTaskDelay(pdMS_TO_TICKS(100));  // 100ms 대기
    }
}

void displayTask(void* parameter) {
    while (true) {
        // UI 업데이트
        updateDisplay();
        
        vTaskDelay(pdMS_TO_TICKS(50));   // 20 FPS
    }
}

void setup() {
    // 센서 태스크 생성 (코어 0)
    xTaskCreatePinnedToCore(
        sensorTask,     // 함수
        "SensorTask",   // 이름
        2048,          // 스택 크기
        NULL,          // 매개변수
        1,             // 우선순위
        NULL,          // 태스크 핸들
        0              // 코어 번호
    );
    
    // 디스플레이 태스크 생성 (코어 1)
    xTaskCreatePinnedToCore(
        displayTask,
        "DisplayTask",
        4096,
        NULL,
        2,
        NULL,
        1
    );
}
```

---

## 🛠️ 커스텀 기능 개발

### 1. 커스텀 센서 추가
```cpp
class CustomSensor {
private:
    int pin;
    float calibrationOffset = 0;
    
public:
    CustomSensor(int sensorPin) : pin(sensorPin) {
        pinMode(pin, INPUT);
    }
    
    float readValue() {
        int rawValue = analogRead(pin);
        float voltage = (rawValue / 4095.0) * 3.3;
        return voltage + calibrationOffset;
    }
    
    void calibrate() {
        float sum = 0;
        for (int i = 0; i < 100; i++) {
            sum += readValue();
            delay(10);
        }
        calibrationOffset = -(sum / 100.0);
    }
};
```

### 2. 플러그인 시스템
```cpp
class Plugin {
public:
    virtual ~Plugin() {}
    virtual bool initialize() = 0;
    virtual void update() = 0;
    virtual String getName() = 0;
};

class WeatherPlugin : public Plugin {
public:
    bool initialize() override {
        // 날씨 API 초기화
        return true;
    }
    
    void update() override {
        // 날씨 정보 업데이트
        if (millis() % 600000 == 0) {  // 10분마다
            fetchWeatherData();
        }
    }
    
    String getName() override {
        return "Weather";
    }
    
private:
    void fetchWeatherData() {
        // HTTP 요청으로 날씨 데이터 가져오기
    }
};

class PluginManager {
private:
    std::vector<Plugin*> plugins;
    
public:
    void addPlugin(Plugin* plugin) {
        if (plugin->initialize()) {
            plugins.push_back(plugin);
            Serial.println("Plugin loaded: " + plugin->getName());
        }
    }
    
    void updateAll() {
        for (auto* plugin : plugins) {
            plugin->update();
        }
    }
};
```

---

## 📦 배포와 OTA 업데이트

### 1. OTA 업데이트
```cpp
#include <ArduinoOTA.h>
#include <HTTPUpdate.h>

class OTAManager {
public:
    void setupOTA() {
        ArduinoOTA.setHostname("m5stack-core3");
        ArduinoOTA.setPassword("ota_password");
        
        ArduinoOTA.onStart([]() {
            String type = (ArduinoOTA.getCommand() == U_FLASH) ? "sketch" : "filesystem";
            Serial.println("Start updating " + type);
            M5.Display.fillScreen(TFT_BLACK);
            M5.Display.drawString("OTA Update Starting...", 10, 100);
        });
        
        ArduinoOTA.onEnd([]() {
            Serial.println("\nOTA End");
            M5.Display.drawString("Update Complete!", 10, 120);
        });
        
        ArduinoOTA.onProgress([](unsigned int progress, unsigned int total) {
            int percentage = (progress / (total / 100));
            Serial.printf("Progress: %u%%\r", percentage);
            drawProgressBar(percentage);
        });
        
        ArduinoOTA.onError([](ota_error_t error) {
            Serial.printf("Error[%u]: ", error);
            M5.Display.drawString("OTA Error!", 10, 140);
        });
        
        ArduinoOTA.begin();
    }
    
    void checkForUpdates() {
        String updateURL = "http://your-server.com/firmware.bin";
        String currentVersion = "1.0.0";
        
        WiFiClient client;
        HTTPUpdate httpUpdate;
        
        t_httpUpdate_return ret = httpUpdate.update(client, updateURL);
        
        switch (ret) {
            case HTTP_UPDATE_FAILED:
                Serial.printf("Update failed. Error: %s\n", httpUpdate.getLastErrorString().c_str());
                break;
            case HTTP_UPDATE_NO_UPDATES:
                Serial.println("No updates available");
                break;
            case HTTP_UPDATE_OK:
                Serial.println("Update successful");
                break;
        }
    }
};

OTAManager otaMgr;
```

---

## 🔍 문제 해결과 디버깅

### 1. 고급 디버깅
```cpp
class DebugLogger {
private:
    static const int LOG_BUFFER_SIZE = 1000;
    String logBuffer[LOG_BUFFER_SIZE];
    int logIndex = 0;
    
public:
    void log(String level, String message) {
        String timestamp = String(millis());
        String logEntry = "[" + timestamp + "] " + level + ": " + message;
        
        logBuffer[logIndex] = logEntry;
        logIndex = (logIndex + 1) % LOG_BUFFER_SIZE;
        
        Serial.println(logEntry);
        
        // 중요한 에러는 SPIFFS에 저장
        if (level == "ERROR" || level == "FATAL") {
            saveLogToFile(logEntry);
        }
    }
    
    void dumpLogs() {
        Serial.println("=== Debug Log Dump ===");
        for (int i = 0; i < LOG_BUFFER_SIZE; i++) {
            int idx = (logIndex + i) % LOG_BUFFER_SIZE;
            if (logBuffer[idx].length() > 0) {
                Serial.println(logBuffer[idx]);
            }
        }
        Serial.println("=== End Log Dump ===");
    }
    
private:
    void saveLogToFile(String logEntry) {
        File file = SPIFFS.open("/error.log", "a");
        if (file) {
            file.println(logEntry);
            file.close();
        }
    }
};

DebugLogger logger;

// 매크로 정의
#define LOG_INFO(msg) logger.log("INFO", msg)
#define LOG_WARN(msg) logger.log("WARN", msg)
#define LOG_ERROR(msg) logger.log("ERROR", msg)
```

### 2. 시스템 모니터링
```cpp
void printSystemStatus() {
    Serial.println("\n=== System Status ===");
    Serial.printf("Uptime: %lu ms\n", millis());
    Serial.printf("Free heap: %d bytes\n", ESP.getFreeHeap());
    Serial.printf("Free PSRAM: %d bytes\n", ESP.getFreePsram());
    Serial.printf("CPU frequency: %d MHz\n", ESP.getCpuFreqMHz());
    Serial.printf("Flash size: %d bytes\n", ESP.getFlashChipSize());
    Serial.printf("WiFi status: %s\n", WiFi.isConnected() ? "Connected" : "Disconnected");
    Serial.printf("Battery: %.2fV (%d%%)\n", battery.getVoltage(), battery.getPercentage());
    Serial.println("====================\n");
}
```

이제 모든 개발 가이드가 완성되었습니다! 각 파트는 실제 개발에 바로 적용할 수 있는 실용적인 코드와 설명을 제공합니다. 🎉
