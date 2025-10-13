/*
 * M5Stack Core3 - BLE Time & Chat System
 * 
 * This program:
 * 1. Waits for Android app connection via BLE
 * 2. Sends current time every 1 second to Android
 * 3. Receives chat messages from Android and displays on screen
 * 4. Provides modular Bluetooth send/receive functions
 * 
 * Features:
 * - BLE communication with Android app (ESP32-S3 compatible)
 * - Real-time clock transmission
 * - Chat message reception and display
 * - Modular Bluetooth functions for easy integration
 * 
 * @author M5Stack Project Team
 * @date 2025-10-13
 */

#include <Arduino.h>
#include <M5Unified.h>
#include "BLEManager.h"

// 전역 객체
BLEManager btManager("M5Stack-Core3");

// 상태 변수
bool bluetoothConnected = false;
unsigned long lastTimeUpdate = 0;
const unsigned long TIME_UPDATE_INTERVAL = 1000; // 1초

// 디스플레이 관련
const int MAX_DISPLAY_LINES = 8;
String displayMessages[MAX_DISPLAY_LINES];
int currentLineIndex = 0;

/**
 * @brief 모듈화된 블루투스 메시지 전송 함수
 * @param message 전송할 메시지
 * @return 전송 성공 여부
 */
bool sendBluetoothMessage(const String& message) {
    if (!bluetoothConnected) {
        Serial.println("[BT] Cannot send - not connected");
        return false;
    }
    
    Serial.printf("[BT TX] %s\n", message.c_str());
    return btManager.sendMessage(message);
}

/**
 * @brief 모듈화된 블루투스 메시지 수신 핸들러 설정
 * @param handler 수신 메시지 처리 함수
 */
void setBluetoothReceiveHandler(void (*handler)(const String&)) {
    btManager.setMessageCallback(handler);
}

/**
 * @brief 전체 디스플레이 업데이트
 */
void updateDisplay() {
    M5.Display.clear();
    M5.Display.setCursor(0, 0);
    M5.Display.setTextColor(TFT_WHITE);
    M5.Display.setTextSize(1);
    
    // 헤더
    M5.Display.setTextColor(TFT_CYAN);
    M5.Display.println("=== M5Stack Core3 Chat ===");
    M5.Display.printf("BT: %s\n", bluetoothConnected ? "Connected" : "Waiting...");
    M5.Display.println("");
    
    // 메시지들 (최신순)
    M5.Display.setTextColor(TFT_WHITE);
    for (int i = 0; i < MAX_DISPLAY_LINES; i++) {
        int displayIndex = (currentLineIndex - 1 - i + MAX_DISPLAY_LINES) % MAX_DISPLAY_LINES;
        if (displayMessages[displayIndex].length() > 0) {
            M5.Display.println(displayMessages[displayIndex]);
        }
    }
}

/**
 * @brief 디스플레이에 메시지 추가
 * @param message 표시할 메시지
 */
void addMessageToDisplay(const String& message) {
    displayMessages[currentLineIndex] = message;
    currentLineIndex = (currentLineIndex + 1) % MAX_DISPLAY_LINES;
    
    // 디스플레이 업데이트
    updateDisplay();
}

/**
 * @brief 현재 시간 문자열 생성
 * @return 현재 시간 문자열 (예: "20:45:30")
 */
String getCurrentTimeString() {
    unsigned long currentMillis = millis();
    unsigned long seconds = (currentMillis / 1000) % 60;
    unsigned long minutes = (currentMillis / 60000) % 60;
    unsigned long hours = (currentMillis / 3600000) % 24;
    
    char timeStr[32];
    sprintf(timeStr, "[TIME] %02lu:%02lu:%02lu", hours, minutes, seconds);
    return String(timeStr);
}

/**
 * @brief 수신된 채팅 메시지 처리
 * @param message 수신된 메시지
 */
void handleReceivedMessage(const String& message) {
    Serial.printf("[BT RX] %s\n", message.c_str());
    
    // 시스템 메시지가 아닌 경우만 디스플레이에 표시
    if (!message.startsWith("[TIME]") && !message.startsWith("[SYSTEM]")) {
        addMessageToDisplay("[Chat] " + message);
    }
}

void setup()
{
    // 시리얼 초기화 (디버깅용)
    Serial.begin(115200);
    delay(1000);
    Serial.println("\n\n=================================");
    Serial.println("M5Stack Core3 - Time & Chat System");
    Serial.println("=================================\n");
    
    // M5Stack Core3 초기화
    M5.begin();
    M5.Display.setTextSize(1);
    M5.Display.fillScreen(TFT_BLACK);
    
    // 초기 디스플레이 설정
    addMessageToDisplay("[SYSTEM] Starting M5Stack Core3...");
    Serial.println("[SYSTEM] M5Stack Core3 initialized");
    
    // 블루투스 초기화
    addMessageToDisplay("[SYSTEM] Initializing Bluetooth...");
    Serial.println("[BT] Starting Bluetooth...");
    
    if (btManager.begin()) {
        addMessageToDisplay("[SYSTEM] Bluetooth started!");
        addMessageToDisplay("Device: M5Stack-Core3");
        Serial.println("[BT] ✓ Bluetooth started!");
    } else {
        addMessageToDisplay("[ERROR] Bluetooth failed!");
        Serial.println("[BT] ✗ Failed to start!");
        while (1) delay(1000);
    }
    
    // 연결 상태 콜백 설정
    btManager.setConnectionCallback([](bool connected) {
        bluetoothConnected = connected;
        if (connected) {
            addMessageToDisplay("[SYSTEM] Android Connected!");
            Serial.println("[BT] ✓ Android app connected!");
            
            // 안드로이드 앱에 연결 메시지 전송
            sendBluetoothMessage("[SYSTEM] M5Stack Core3 connected and ready!");
        } else {
            addMessageToDisplay("[SYSTEM] Disconnected! Waiting...");
            Serial.println("[BT] ✗ Android app disconnected!");
        }
    });
    
    // 메시지 수신 콜백 설정
    setBluetoothReceiveHandler(handleReceivedMessage);
    
    // 블루투스 연결 대기 메시지
    addMessageToDisplay("[SYSTEM] Waiting for Android app...");
    addMessageToDisplay("Please connect via Bluetooth");
    
    Serial.println("[SYSTEM] Waiting for Android app connection...");
    Serial.println("[SYSTEM] Please pair and connect from Android app\n");
}

void loop()
{
    // 블루투스 업데이트 (연결 상태 확인 및 메시지 수신)
    btManager.update();
    
    // 블루투스 연결이 끊어진 경우 재연결 대기
    if (!bluetoothConnected) {
        static unsigned long lastCheck = 0;
        if (millis() - lastCheck > 5000) {
            Serial.println("[SYSTEM] Waiting for reconnection...");
            lastCheck = millis();
        }
        delay(100);
        return;
    }
    
    // 1초마다 시간 정보를 안드로이드로 전송
    unsigned long currentTime = millis();
    if (currentTime - lastTimeUpdate >= TIME_UPDATE_INTERVAL) {
        String timeMessage = getCurrentTimeString();
        
        // 안드로이드로 시간 전송
        if (sendBluetoothMessage(timeMessage)) {
            Serial.printf("[TIME SENT] %s\n", timeMessage.c_str());
        }
        
        lastTimeUpdate = currentTime;
    }
    
    // M5Stack 버튼 처리
    M5.update();
    
    // A 버튼: 테스트 메시지 전송
    if (M5.BtnA.wasPressed()) {
        String testMsg = "[TEST] Button A pressed at " + String(millis()/1000) + "s";
        sendBluetoothMessage(testMsg);
        addMessageToDisplay("[Local] Button A pressed");
        Serial.println("[BUTTON] A button pressed - test message sent");
    }
    
    // B 버튼: 디스플레이 클리어
    if (M5.BtnB.wasPressed()) {
        for (int i = 0; i < MAX_DISPLAY_LINES; i++) {
            displayMessages[i] = "";
        }
        currentLineIndex = 0;
        updateDisplay();
        addMessageToDisplay("[Local] Display cleared");
        Serial.println("[BUTTON] B button pressed - display cleared");
    }
    
    // C 버튼: 시스템 상태 전송
    if (M5.BtnC.wasPressed()) {
        String statusMsg = "[STATUS] M5Stack running for " + String(millis()/1000) + " seconds";
        sendBluetoothMessage(statusMsg);
        addMessageToDisplay("[Local] Status sent");
        Serial.println("[BUTTON] C button pressed - status sent");
    }
    
    // 짧은 지연으로 CPU 사용량 조절
    delay(50);
}
