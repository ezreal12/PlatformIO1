/**
 * @file BluetoothManager.h
 * @brief M5Stack Core3 블루투스 클래식 통신 관리 클래스
 * 
 * ESP32-S3의 블루투스 클래식(SPP)을 사용하여 안드로이드 앱과 통신합니다.
 * 1줄의 코드로 간편하게 메시지를 전송할 수 있습니다.
 * 
 * @author M5Stack LLM Project Team
 * @date 2025-01-12
 */

#ifndef BLUETOOTH_MANAGER_H
#define BLUETOOTH_MANAGER_H

#include <Arduino.h>
#include <BluetoothSerial.h>

/**
 * @class BluetoothManager
 * @brief 블루투스 통신을 간단하게 관리하는 클래스
 * 
 * 사용 예시:
 * @code
 * BluetoothManager btManager("M5Stack-Core3");
 * btManager.begin();
 * 
 * // 연결 대기
 * while (!btManager.isConnected()) {
 *     delay(100);
 * }
 * 
 * // 메시지 전송 (1줄로!)
 * btManager.sendMessage("Hello Android!");
 * @endcode
 */
class BluetoothManager {
public:
    /**
     * @brief 생성자
     * @param deviceName 블루투스 장치 이름 (기본값: "M5Stack-Core3")
     */
    explicit BluetoothManager(const String& deviceName = "M5Stack-Core3");
    
    /**
     * @brief 소멸자
     */
    ~BluetoothManager();
    
    /**
     * @brief 블루투스 초기화 및 시작
     * @return 성공 여부
     */
    bool begin();
    
    /**
     * @brief 블루투스 종료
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
     * btManager.sendMessage("LLM 응답: 안녕하세요!");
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
     * btManager.setMessageCallback([](const String& msg) {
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
     * @return 블루투스 장치 이름
     */
    String getDeviceName() const;
    
private:
    BluetoothSerial m_serialBT;           ///< 블루투스 시리얼 객체
    String m_deviceName;                  ///< 블루투스 장치 이름
    bool m_initialized;                   ///< 초기화 여부
    bool m_wasConnected;                  ///< 이전 연결 상태
    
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
};

#endif // BLUETOOTH_MANAGER_H
