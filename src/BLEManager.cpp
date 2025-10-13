/**
 * @file BLEManager.cpp
 * @brief M5Stack Core3 BLE 통신 관리 클래스 구현
 */

#include "BLEManager.h"

/**
 * @brief 생성자
 */
BLEManager::BLEManager(const String& deviceName)
    : m_deviceName(deviceName)
    , m_initialized(false)
    , m_wasConnected(false)
    , m_pServer(nullptr)
    , m_pService(nullptr)
    , m_pTxCharacteristic(nullptr)
    , m_pRxCharacteristic(nullptr)
    , m_deviceConnected(false)
    , m_messageCallback(nullptr)
    , m_connectionCallback(nullptr)
{
}

/**
 * @brief 소멸자
 */
BLEManager::~BLEManager()
{
    end();
}

/**
 * @brief BLE 초기화 및 시작
 */
bool BLEManager::begin()
{
    if (m_initialized) {
        Serial.println("[BLE] 이미 초기화되었습니다.");
        return true;
    }
    
    Serial.println("[BLE] BLE 초기화 중...");
    
    // NimBLE 초기화
    NimBLEDevice::init(m_deviceName.c_str());
    
    // BLE 서버 생성
    m_pServer = NimBLEDevice::createServer();
    if (!m_pServer) {
        Serial.println("[BLE] ✗ 서버 생성 실패!");
        return false;
    }
    
    // 연결 콜백 설정
    m_pServer->setCallbacks(new ServerCallbacks(this));
    
    // Nordic UART Service 생성
    m_pService = m_pServer->createService(SERVICE_UUID);
    if (!m_pService) {
        Serial.println("[BLE] ✗ 서비스 생성 실패!");
        return false;
    }
    
    // TX Characteristic (ESP32 → 안드로이드)
    m_pTxCharacteristic = m_pService->createCharacteristic(
        CHARACTERISTIC_UUID_TX,
        NIMBLE_PROPERTY::NOTIFY
    );
    
    // RX Characteristic (안드로이드 → ESP32)
    m_pRxCharacteristic = m_pService->createCharacteristic(
        CHARACTERISTIC_UUID_RX,
        NIMBLE_PROPERTY::WRITE
    );
    m_pRxCharacteristic->setCallbacks(new CharacteristicCallbacks(this));
    
    // 서비스 시작
    m_pService->start();
    
    // Advertising 시작
    NimBLEAdvertising* pAdvertising = NimBLEDevice::getAdvertising();
    pAdvertising->addServiceUUID(SERVICE_UUID);
    pAdvertising->setScanResponse(true);
    pAdvertising->setMinPreferred(0x06);  // 최소 connection interval
    pAdvertising->setMaxPreferred(0x12);  // 최대 connection interval
    pAdvertising->start();
    
    m_initialized = true;
    m_wasConnected = false;
    
    Serial.println("[BLE] ✓ BLE 시작 성공!");
    Serial.printf("[BLE] 장치 이름: %s\n", m_deviceName.c_str());
    Serial.println("[BLE] 안드로이드 앱에서 연결하세요.");
    Serial.println("[BLE] Service UUID: " SERVICE_UUID);
    
    return true;
}

/**
 * @brief BLE 종료
 */
void BLEManager::end()
{
    if (m_initialized) {
        NimBLEDevice::deinit(true);
        m_initialized = false;
        Serial.println("[BLE] BLE 종료됨");
    }
}

/**
 * @brief 연결 상태 확인
 */
bool BLEManager::isConnected()
{
    return m_deviceConnected;
}

/**
 * @brief 메시지 전송 (핵심 기능!)
 */
bool BLEManager::sendMessage(const String& message)
{
    if (!m_initialized) {
        Serial.println("[BLE] ✗ BLE가 초기화되지 않았습니다.");
        return false;
    }
    
    if (!isConnected()) {
        Serial.println("[BLE] ✗ 연결되지 않았습니다.");
        return false;
    }
    
    if (!m_pTxCharacteristic) {
        Serial.println("[BLE] ✗ TX Characteristic이 없습니다.");
        return false;
    }
    
    // 메시지에 개행 문자 추가 (기존 BluetoothSerial과 동일)
    String msgWithNewline = message + "\n";
    
    // BLE는 최대 512바이트까지 전송 가능 (NimBLE 기본값)
    // 큰 메시지는 여러 번에 나누어 전송
    const size_t MAX_CHUNK_SIZE = 500;
    size_t totalLen = msgWithNewline.length();
    size_t offset = 0;
    
    while (offset < totalLen) {
        size_t chunkSize = min(MAX_CHUNK_SIZE, totalLen - offset);
        String chunk = msgWithNewline.substring(offset, offset + chunkSize);
        
        m_pTxCharacteristic->setValue(chunk.c_str());
        m_pTxCharacteristic->notify();
        
        offset += chunkSize;
        
        // 여러 패킷 전송 시 간격
        if (offset < totalLen) {
            delay(20);
        }
    }
    
    Serial.printf("[BLE] ✓ 전송: %s\n", message.c_str());
    
    return true;
}

/**
 * @brief 메시지 수신 확인
 */
bool BLEManager::hasMessage()
{
    return m_rxBuffer.length() > 0;
}

/**
 * @brief 메시지 수신
 */
String BLEManager::receiveMessage()
{
    if (!hasMessage()) {
        return "";
    }
    
    // 개행 문자를 기준으로 메시지 분리
    int newlinePos = m_rxBuffer.indexOf('\n');
    if (newlinePos == -1) {
        // 개행 문자가 없으면 전체 버퍼 반환
        String message = m_rxBuffer;
        m_rxBuffer = "";
        message.trim();
        
        if (message.length() > 0) {
            Serial.printf("[BLE] ✓ 수신: %s\n", message.c_str());
        }
        
        return message;
    }
    
    // 개행 문자 이전까지만 추출
    String message = m_rxBuffer.substring(0, newlinePos);
    m_rxBuffer = m_rxBuffer.substring(newlinePos + 1);
    message.trim();
    
    if (message.length() > 0) {
        Serial.printf("[BLE] ✓ 수신: %s\n", message.c_str());
    }
    
    return message;
}

/**
 * @brief 메시지 수신 콜백 설정
 */
void BLEManager::setMessageCallback(void (*callback)(const String&))
{
    m_messageCallback = callback;
}

/**
 * @brief 연결 상태 변경 콜백 설정
 */
void BLEManager::setConnectionCallback(void (*callback)(bool))
{
    m_connectionCallback = callback;
}

/**
 * @brief 주기적 업데이트 (loop()에서 호출)
 */
void BLEManager::update()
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
String BLEManager::getDeviceName() const
{
    return m_deviceName;
}

/**
 * @brief 연결 상태 변경 감지 (private)
 */
void BLEManager::checkConnectionStatus()
{
    bool currentlyConnected = isConnected();
    
    // 상태가 변경되었을 때만 처리
    if (currentlyConnected != m_wasConnected) {
        if (currentlyConnected) {
            Serial.println("[BLE] ✓ 안드로이드 앱이 연결되었습니다!");
        } else {
            Serial.println("[BLE] ✗ 안드로이드 앱 연결이 해제되었습니다.");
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
void BLEManager::processIncomingMessages()
{
    while (hasMessage()) {
        String message = receiveMessage();
        
        if (message.length() > 0 && m_messageCallback != nullptr) {
            m_messageCallback(message);
        }
    }
}

// ====================
// 콜백 핸들러 구현
// ====================

/**
 * @brief 서버 연결 콜백
 */
void ServerCallbacks::onConnect(NimBLEServer* pServer)
{
    m_manager->m_deviceConnected = true;
    Serial.println("[BLE] 클라이언트 연결됨");
}

/**
 * @brief 서버 연결 해제 콜백
 */
void ServerCallbacks::onDisconnect(NimBLEServer* pServer)
{
    m_manager->m_deviceConnected = false;
    Serial.println("[BLE] 클라이언트 연결 해제됨");
    
    // 자동으로 다시 advertising 시작
    delay(500);
    NimBLEDevice::getAdvertising()->start();
    Serial.println("[BLE] Advertising 재시작...");
}

/**
 * @brief Characteristic 쓰기 콜백 (데이터 수신)
 */
void CharacteristicCallbacks::onWrite(NimBLECharacteristic* pCharacteristic)
{
    std::string value = pCharacteristic->getValue();
    if (value.length() > 0) {
        // 수신 버퍼에 추가
        m_manager->m_rxBuffer += String(value.c_str());
    }
}
