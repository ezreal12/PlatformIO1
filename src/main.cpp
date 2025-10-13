/*
 * M5Stack Core3 + LLM Module - BLE Assistant
 * 
 * This program connects to Android app via BLE (Bluetooth Low Energy) and sends LLM responses.
 * 
 * Features:
 * - BLE communication with Android app (ESP32-S3 compatible)
 * - LLM integration for AI responses
 * - Real-time message transmission
 * 
 * Note: ESP32-S3 does not support Bluetooth Classic, so we use BLE instead.
 * 
 * @author M5Stack LLM Project Team
 * @date 2025-01-12
 */

#include <Arduino.h>
#include <M5Unified.h>
#include <M5ModuleLLM.h>
#include "BLEManager.h"

// 전역 객체
M5ModuleLLM module_llm;
BLEManager btManager("M5Stack-Core3");

// 작업 ID
String llm_work_id;

// 상태 변수
bool bluetoothConnected = false;
bool llmInitialized = false;

/**
 * @brief LLM 모듈 초기화
 */
bool initializeLLM()
{
    M5.Display.println("[LLM] Initializing...");
    Serial.println("[LLM] Initializing LLM Module...");
    
    /* Initialize module serial port */
    // For CoreS3, use Port C (GPIO 18 = RX, GPIO 17 = TX)
    int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);
    int txd = M5.getPin(m5::pin_name_t::port_c_txd);
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);

    /* Initialize LLM module */
    module_llm.begin(&Serial2);

    /* Check if module is connected */
    M5.Display.println("[LLM] Checking connection...");
    Serial.println("[LLM] Checking connection...");
    
    int retryCount = 0;
    while (retryCount < 10) {
        if (module_llm.checkConnection()) {
            M5.Display.println("[LLM] Connected!");
            Serial.println("[LLM] ✓ Connected!");
            break;
        }
        delay(1000);
        retryCount++;
        M5.Display.printf("[LLM] Retry %d/10...\n", retryCount);
    }
    
    if (retryCount >= 10) {
        M5.Display.println("[LLM] Connection failed!");
        Serial.println("[LLM] ✗ Connection failed!");
        return false;
    }

    /* Reset LLM Module */
    M5.Display.println("[LLM] Resetting...");
    Serial.println("[LLM] Resetting module...");
    module_llm.sys.reset();
    delay(3000);

    /* Setup LLM and save work ID */
    M5.Display.println("[LLM] Setting up...");
    Serial.println("[LLM] Setting up work session...");
    llm_work_id = module_llm.llm.setup();
    
    if (llm_work_id.length() > 0) {
        M5.Display.println("[LLM] Ready!");
        M5.Display.printf("Work ID: %s\n", llm_work_id.c_str());
        Serial.printf("[LLM] ✓ Ready! Work ID: %s\n", llm_work_id.c_str());
        return true;
    } else {
        M5.Display.println("[LLM] Setup failed!");
        Serial.println("[LLM] ✗ Setup failed!");
        return false;
    }
}

void setup()
{
    // 시리얼 초기화 (디버깅용)
    Serial.begin(115200);
    delay(1000);
    Serial.println("\n\n=================================");
    Serial.println("M5Stack Core3 + LLM + Bluetooth");
    Serial.println("=================================\n");
    
    // M5Stack Core3 초기화
    M5.begin();
    M5.Display.setTextSize(2);
    M5.Display.setTextScroll(true);
    M5.Display.fillScreen(TFT_BLACK);
    M5.Display.setTextColor(TFT_WHITE);
    M5.Display.println("M5Stack Core3");
    M5.Display.println("LLM + Bluetooth Assistant\n");
    
    // 블루투스 초기화
    M5.Display.println("[BT] Starting...");
    Serial.println("[BT] Starting Bluetooth...");
    
    if (btManager.begin()) {
        M5.Display.println("[BT] Started!");
        M5.Display.println("Device: M5Stack-Core3\n");
        Serial.println("[BT] ✓ Bluetooth started!");
    } else {
        M5.Display.println("[BT] Failed!");
        Serial.println("[BT] ✗ Failed to start!");
        while (1) delay(1000);
    }
    
    // 연결 상태 콜백 설정
    btManager.setConnectionCallback([](bool connected) {
        bluetoothConnected = connected;
        if (connected) {
            M5.Display.setTextColor(TFT_GREEN);
            M5.Display.println("\n[BT] Android Connected!\n");
            M5.Display.setTextColor(TFT_WHITE);
            
            // 안드로이드 앱에 연결 메시지 전송
            btManager.sendMessage("[SYSTEM] M5Stack Core3 connected!");
        } else {
            M5.Display.setTextColor(TFT_RED);
            M5.Display.println("\n[BT] Disconnected!\n");
            M5.Display.setTextColor(TFT_WHITE);
        }
    });
    
    // 메시지 수신 콜백 설정
    btManager.setMessageCallback([](const String& message) {
        M5.Display.printf("[BT RX] %s\n", message.c_str());
    });
    
    // 블루투스 연결 대기
    M5.Display.setTextColor(TFT_YELLOW);
    M5.Display.println("Waiting for Android app...");
    M5.Display.println("Please connect via Bluetooth\n");
    M5.Display.setTextColor(TFT_WHITE);
    
    Serial.println("[SYSTEM] Waiting for Android app connection...");
    Serial.println("[SYSTEM] Please pair and connect from Android app\n");
    
    // 블루투스 연결될 때까지 대기
    while (!bluetoothConnected) {
        btManager.update();
        delay(100);
    }
    
    // 연결 후 LLM 초기화
    M5.Display.println("\n--- Initializing LLM ---\n");
    Serial.println("\n[SYSTEM] Android connected! Initializing LLM...\n");
    
    llmInitialized = initializeLLM();
    
    if (llmInitialized) {
        M5.Display.setTextColor(TFT_GREEN);
        M5.Display.println("\n=== System Ready ===\n");
        M5.Display.setTextColor(TFT_WHITE);
        
        Serial.println("\n[SYSTEM] ✓ All systems ready!");
        Serial.println("[SYSTEM] Starting main loop...\n");
        
        // 안드로이드 앱에 준비 완료 메시지 전송
        btManager.sendMessage("[SYSTEM] LLM initialized. Ready to answer questions!");
    } else {
        M5.Display.setTextColor(TFT_RED);
        M5.Display.println("\n=== LLM Init Failed ===\n");
        M5.Display.setTextColor(TFT_WHITE);
        
        Serial.println("\n[SYSTEM] ✗ LLM initialization failed!");
        
        btManager.sendMessage("[ERROR] LLM initialization failed!");
        while (1) delay(1000);
    }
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
    
    // LLM이 초기화되지 않은 경우
    if (!llmInitialized) {
        delay(100);
        return;
    }
    
    /* Example: Ask simple math questions and send responses via Bluetooth */
    static int question_number = 0;
    question_number++;
    
    std::string question;
    
    // Alternate between different types of questions
    switch (question_number % 3) {
        case 0:
            question = "What is " + std::to_string(question_number) + " + " + 
                      std::to_string(question_number) + " equal to?";
            break;
        case 1:
            question = "Tell me a fun fact about the number " + std::to_string(question_number);
            break;
        case 2:
            question = "What is the square of " + std::to_string(question_number) + "?";
            break;
    }

    // Display question on screen
    M5.Display.setTextColor(TFT_GREEN);
    M5.Display.printf("Q%d: %s\n", question_number, question.c_str());
    Serial.printf("\n[Q%d] %s\n", question_number, question.c_str());
    
    // Send question to Android app
    String questionMsg = "[Q" + String(question_number) + "] " + String(question.c_str());
    btManager.sendMessage(questionMsg);
    
    // Display status
    M5.Display.setTextColor(TFT_YELLOW);
    M5.Display.println("Processing...");

    /* Send question to LLM and send result to Android via Bluetooth */
    String fullResponse = "";
    
    module_llm.llm.inferenceAndWaitResult(llm_work_id, question.c_str(), [&fullResponse](String& result) {
        // Accumulate response
        fullResponse += result;
    });
    
    // Display response on screen (abbreviated)
    M5.Display.setTextColor(TFT_CYAN);
    if (fullResponse.length() > 50) {
        M5.Display.println(fullResponse.substring(0, 47) + "...");
    } else {
        M5.Display.println(fullResponse);
    }
    
    Serial.printf("[A%d] %s\n", question_number, fullResponse.c_str());
    
    // Send response to Android app (핵심 기능!)
    String responseMsg = "[A" + String(question_number) + "] " + fullResponse;
    btManager.sendMessage(responseMsg);
    
    M5.Display.setTextColor(TFT_GREEN);
    M5.Display.println("✓ Sent to Android\n");
    M5.Display.println("---\n");

    // Wait before next question
    delay(5000);
    
    // Clear screen every 3 questions to avoid clutter
    if (question_number % 3 == 0) {
        delay(2000);
        M5.Display.clear();
        M5.Display.setCursor(0, 0);
        M5.Display.setTextColor(TFT_WHITE);
        M5.Display.println("=== BT LLM Assistant ===");
        M5.Display.printf("Connected: %s\n\n", bluetoothConnected ? "Yes" : "No");
    }
}
