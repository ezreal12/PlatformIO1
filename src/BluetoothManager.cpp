/**
 * @file BluetoothManager.cpp
 * @brief M5Stack Core3 블루투스 클래식 통신 관리 클래스 구현
 */

#include "BluetoothManager.h"

/**
 * @brief 생성자
 */
BluetoothManager::BluetoothManager(const String& deviceName)
    : m_deviceName(deviceName)
    , m_initialized(false)
    , m_wasConnected(false)
    , m_messageCallback(nullptr)
    , m_connectionCallback(nullptr)
{
}

/**
 * @brief 소멸자
 */
BluetoothManager::~BluetoothManager()
{
    end();
}

/**
 * @brief 블루투스 초기화 및 시작
 */
bool BluetoothManager::begin()
{
    if (m_initialized) {
        Serial.println("[BT] 이미 초기화되었습니다.");
        return true;
    }
    
    Serial.println("[BT] 블루투스 초기화 중...");
    
    // 블루투스 시작
    if (!m_serialBT.begin(m_deviceName)) {
        Serial.println("[BT] ✗ 블루투스 시작 실패!");
        return false;
    }
    
    m_initialized = true;
    m_wasConnected = false;
    
    Serial.println("[BT] ✓ 블루투스 시작 성공!");
    Serial.printf("[BT] 장치 이름: %s\n", m_deviceName.c_str());
    Serial.println("[BT] 안드로이드 앱에서 페어링 후 연결하세요.");
    
    return true;
}

/**
 * @brief 블루투스 종료
 */
void BluetoothManager::end()
{
    if (m_initialized) {
        m_serialBT.end();
        m_initialized = false;
        Serial.println("[BT] 블루투스 종료됨");
    }
}

/**
 * @brief 연결 상태 확인
 */
bool BluetoothManager::isConnected()
{
    if (!m_initialized) {
        return false;
    }
    
    return m_serialBT.hasClient();
}

/**
 * @brief 메시지 전송 (핵심 기능!)
 */
bool BluetoothManager::sendMessage(const String& message)
{
    if (!m_initialized) {
        Serial.println("[BT] ✗ 블루투스가 초기화되지 않았습니다.");
        return false;
    }
    
    if (!isConnected()) {
        Serial.println("[BT] ✗ 연결되지 않았습니다.");
        return false;
    }
    
    // 메시지 전송 (개행 문자 추가)
    m_serialBT.println(message);
    
    Serial.printf("[BT] ✓ 전송: %s\n", message.c_str());
    
    return true;
}

/**
 * @brief 메시지 수신 확인
 */
bool BluetoothManager::hasMessage()
{
    if (!m_initialized) {
        return false;
    }
    
    return m_serialBT.available() > 0;
}

/**
 * @brief 메시지 수신
 */
String BluetoothManager::receiveMessage()
{
    if (!hasMessage()) {
        return "";
    }
    
    String message = m_serialBT.readStringUntil('\n');
    message.trim();  // 앞뒤 공백 제거
    
    if (message.length() > 0) {
        Serial.printf("[BT] ✓ 수신: %s\n", message.c_str());
    }
    
    return message;
}

/**
 * @brief 메시지 수신 콜백 설정
 */
void BluetoothManager::setMessageCallback(void (*callback)(const String&))
{
    m_messageCallback = callback;
}

/**
 * @brief 연결 상태 변경 콜백 설정
 */
void BluetoothManager::setConnectionCallback(void (*callback)(bool))
{
    m_connectionCallback = callback;
}

/**
 * @brief 주기적 업데이트 (loop()에서 호출)
 */
void BluetoothManager::update()
{
    if (!m_initialized) {
        return;
    }
    
    // 연결 상태 변경 감지
    checkConnectionStatus();
    
    // 수신 메시지 처리
    processIncomingMessages();
}

/**
 * @brief 장치 이름 가져오기
 */
String BluetoothManager::getDeviceName() const
{
    return m_deviceName;
}

/**
 * @brief 연결 상태 변경 감지 (private)
 */
void BluetoothManager::checkConnectionStatus()
{
    bool currentlyConnected = isConnected();
    
    // 상태가 변경되었을 때만 처리
    if (currentlyConnected != m_wasConnected) {
        if (currentlyConnected) {
            Serial.println("[BT] ✓ 안드로이드 앱이 연결되었습니다!");
        } else {
            Serial.println("[BT] ✗ 안드로이드 앱 연결이 해제되었습니다.");
        }
        
        // 콜백 호출
        if (m_connectionCallback != nullptr) {
            m_connectionCallback(currentlyConnected);
        }
        
        m_wasConnected = currentlyConnected;
    }
}

/**
 * @brief 수신 메시지 처리 (private)
 */
void BluetoothManager::processIncomingMessages()
{
    while (hasMessage()) {
        String message = receiveMessage();
        
        if (message.length() > 0 && m_messageCallback != nullptr) {
            m_messageCallback(message);
        }
    }
}
