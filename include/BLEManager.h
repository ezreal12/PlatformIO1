/**
 * @file BLEManager.h
 * @brief M5Stack Core3 BLE 통신 관리 클래스 (ESP32-S3 호환)
 * 
 * ESP32-S3는 Bluetooth Classic을 지원하지 않으므로 BLE (Bluetooth Low Energy)를 사용합니다.
 * Nordic UART Service (NUS) 프로토콜을 사용하여 기존 BluetoothSerial과 유사한 인터페이스를 제공합니다.
 * 
 * @author M5Stack LLM Project Team
 * @date 2025-01-12
 */

#ifndef BLE_MANAGER_H
#define BLE_MANAGER_H

#include <Arduino.h>
#include <NimBLEDevice.h>

// Nordic UART Service UUID (표준)
#define SERVICE_UUID        "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
#define CHARACTERISTIC_UUID_RX "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"  // 수신 (안드로이드 → ESP32)
#define CHARACTERISTIC_UUID_TX "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"  // 전송 (ESP32 → 안드로이드)

/**
 * @class BLEManager
 * @brief BLE 통신을 간단하게 관리하는 클래스
 * 
 * 기존 BluetoothManager와 호환되는 API를 제공하지만 내부적으로는 BLE를 사용합니다.
 * 
 * 사용 예시:
 * @code
 * BLEManager bleManager("M5Stack-Core3");
 * bleManager.begin();
 * 
 * // 연결 대기
 * while (!bleManager.isConnected()) {
 *     delay(100);
 * }
 * 
 * // 메시지 전송 (기존과 동일한 API!)
 * bleManager.sendMessage("Hello Android!");
 * @endcode
 */
class BLEManager {
public:
    /**
     * @brief 생성자
     * @param deviceName BLE 장치 이름 (기본값: "M5Stack-Core3")
     */
    explicit BLEManager(const String& deviceName = "M5Stack-Core3");
    
    /**
     * @brief 소멸자
     */
    ~BLEManager();
    
    /**
     * @brief BLE 초기화 및 시작
     * @return 성공 여부
     */
    bool begin();
    
    /**
     * @brief BLE 종료
     */
    void end();
    
    /**
     * @brief 연결 상태 확인
     * @return true: 연결됨, false: 연결 안됨
     */
    bool isConnected();
    
    /**
     * @brief 메시지 전송 (핵심 기능 - 1줄로 사용 가능!)
     * 
     * 사용 예시:
     * @code
     * bleManager.sendMessage("LLM 응답: 안녕하세요!");
     * @endcode
     * 
     * @param message 전송할 메시지
     * @return 성공 여부
     */
    bool sendMessage(const String& message);
    
    /**
     * @brief 메시지 수신 확인
     * @return true: 수신할 메시지가 있음, false: 없음
     */
    bool hasMessage();
    
    /**
     * @brief 메시지 수신
     * @return 수신된 메시지 (없으면 빈 문자열)
     */
    String receiveMessage();
    
    /**
     * @brief 메시지 수신 콜백 설정
     * @param callback 메시지 수신 시 호출될 함수
     * 
     * 사용 예시:
     * @code
     * bleManager.setMessageCallback([](const String& msg) {
     *     Serial.println("수신: " + msg);
     * });
     * @endcode
     */
    void setMessageCallback(void (*callback)(const String&));
    
    /**
     * @brief 연결 상태 변경 콜백 설정
     * @param callback 연결 상태 변경 시 호출될 함수 (true: 연결, false: 해제)
     */
    void setConnectionCallback(void (*callback)(bool));
    
    /**
     * @brief 주기적으로 호출해야 하는 업데이트 함수
     * loop()에서 호출하세요.
     */
    void update();
    
    /**
     * @brief 장치 이름 가져오기
     * @return BLE 장치 이름
     */
    String getDeviceName() const;
    
private:
    String m_deviceName;                      ///< BLE 장치 이름
    bool m_initialized;                       ///< 초기화 여부
    bool m_wasConnected;                      ///< 이전 연결 상태
    
    NimBLEServer* m_pServer;                  ///< BLE 서버
    NimBLEService* m_pService;                ///< Nordic UART Service
    NimBLECharacteristic* m_pTxCharacteristic; ///< TX (전송용)
    NimBLECharacteristic* m_pRxCharacteristic; ///< RX (수신용)
    
    String m_rxBuffer;                        ///< 수신 버퍼
    bool m_deviceConnected;                   ///< 현재 연결 상태
    
    void (*m_messageCallback)(const String&);  ///< 메시지 수신 콜백
    void (*m_connectionCallback)(bool);        ///< 연결 상태 콜백
    
    /**
     * @brief 연결 상태 변경 감지 및 콜백 호출
     */
    void checkConnectionStatus();
    
    /**
     * @brief 수신 메시지 처리
     */
    void processIncomingMessages();
    
    // BLE 콜백 핸들러 (friend class로 접근 허용)
    friend class ServerCallbacks;
    friend class CharacteristicCallbacks;
};

/**
 * @class ServerCallbacks
 * @brief BLE 서버 연결/해제 콜백
 */
class ServerCallbacks: public NimBLEServerCallbacks {
private:
    BLEManager* m_manager;
    
public:
    ServerCallbacks(BLEManager* manager) : m_manager(manager) {}
    
    void onConnect(NimBLEServer* pServer) override;
    void onDisconnect(NimBLEServer* pServer) override;
};

/**
 * @class CharacteristicCallbacks
 * @brief BLE Characteristic 쓰기 콜백 (데이터 수신)
 */
class CharacteristicCallbacks: public NimBLECharacteristicCallbacks {
private:
    BLEManager* m_manager;
    
public:
    CharacteristicCallbacks(BLEManager* manager) : m_manager(manager) {}
    
    void onWrite(NimBLECharacteristic* pCharacteristic) override;
};

#endif // BLE_MANAGER_H
