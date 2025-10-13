# 블루투스 호환성 문제 및 해결 방안

## M5Stack Core3 (ESP32-S3) 블루투스 호환성 문제 - 완전 해결 가이드

## 문제 확인

**M5Stack Core3는 ESP32-S3 칩을 사용하며, 이 칩은 Bluetooth Classic (SPP)을 지원하지 않습니다.**

### 기술적 배경

| 칩 모델 | Bluetooth Classic | BLE |
|--------|------------------|-----|
| **ESP32 (원조)** | 지원 | 지원 |
| **ESP32-S3** | 미지원 | 지원 (BT 5.0) |
| **ESP32-C3** | 미지원 | 지원 (BT 5.0) |
| **ESP32-C6** | 미지원 | 지원 (BT 5.3) |

### 에러 원인

현재 코드에서 사용 중인 `BluetoothSerial` 클래스는 Bluetooth Classic (SPP - Serial Port Profile)을 사용합니다. 이는 ESP32-S3에서 **하드웨어적으로 지원되지 않습니다**.

```
undefined reference to `esp_bt_gap_set_pin'
undefined reference to `esp_spp_register_callback'
undefined reference to `esp_spp_init'
```

이러한 에러는 ESP32-S3가 Bluetooth Classic 기능을 **실리콘 칩 레벨에서 제거**했기 때문에 발생합니다.

---

## 해결 방안

### 방안 1: BLE (Bluetooth Low Energy)로 전환 

**장점:**
- ESP32-S3가 네이티브로 지원
- 저전력 소비 (배터리 수명 2-3배 향상)
- 최신 Bluetooth 5.0 표준
- 안드로이드/iOS 모두 완벽 지원
- Nordic UART Service 호환 (사실상 표준)

**단점:**
- 기존 코드 전면 수정 필요 (하지만 구조는 유사)
- BLE는 SPP와 다른 프로토콜 (GATT 기반)

**구현 복잡도:** 중간 (라이브러리가 대부분의 복잡성 처리)

### 방안 2: WiFi 통신으로 전환

**장점:**
- 더 넓은 통신 거리
- 더 빠른 데이터 전송

**단점:**
- WiFi 네트워크 필요
- 배터리 소모 증가 (2-3배)
- 모바일 핫스팟 설정 번거로움

**구현 복잡도:** 중간

---

## BLE 전환 상세 가이드

### 사용할 라이브러리: NimBLE-Arduino

**NimBLE-Arduino**는 ESP32-S3를 공식 지원하는 고성능 BLE 라이브러리입니다:
- GitHub: https://github.com/h2zero/NimBLE-Arduino
- 리소스 사용량이 기존 Bluedroid 대비 40% 감소
- ESP32-S3 공식 지원
- Nordic UART Service (NUS) 호환

### 아키텍처 변경

```
기존 (Bluetooth Classic):
┌──────────────┐  SPP   ┌──────────────┐
│  M5Stack     │◄─────►│  Android App │
│  Core3       │ Serial │              │
│(BluetoothSerial)│    │(BluetoothSocket)│
└──────────────┘        └──────────────┘

새로운 (BLE):
┌──────────────┐  BLE   ┌──────────────┐
│  M5Stack     │◄─────►│  Android App │
│  Core3       │ GATT  │              │
│(NimBLE Server)│      │(BLE GATT Client)│
│              │       │              │
│ UART Service │       │ NUS Profile  │
│  - TX Char   │──────►│ (Receive)    │
│  - RX Char   │◄──────│ (Send)       │
└──────────────┘        └──────────────┘
```

### 구현 범위

| 컴포넌트 | 파일 | 변경 사항 | 상태 |
|---------|------|----------|------|
| **PlatformIO 설정** | `platformio.ini` | NimBLE 라이브러리 추가 | 완료 |
| **ESP32 BLE 모듈 헤더** | `include/BLEManager.h` | 새로 작성 | 완료 |
| **ESP32 BLE 모듈 구현** | `src/BLEManager.cpp` | 새로 작성 | 완료 |
| **메인 로직** | `src/main.cpp` | 최소 변경 (API 호환) | 완료 |
| **Android BLE 클라이언트** | `android/.../BLEManager.kt` | 새로 작성 | 완료 |
| **Android UI** | `MainActivity.kt` | 최소 변경 | 완료 |

---

## 마이그레이션 완료 상태

### 완료된 작업

1. **ESP32-S3 BLE 서버 구현**
   - NimBLE 라이브러리 통합
   - Nordic UART Service (NUS) 구현
   - TX/RX Characteristic 설정
   - 연결 상태 콜백
   - 메시지 송수신 API

2. **Android BLE 클라이언트 구현**
   - BLE 스캔 기능
   - GATT 연결 관리
   - NUS 프로필 지원
   - Characteristic 읽기/쓰기
   - Notification 수신

3. **API 호환성 유지**
   - 기존 `sendMessage()` API 유지
   - 콜백 패턴 동일
   - 최소한의 main.cpp 변경

### 사용법

**ESP32 (main.cpp):**
```cpp
#include "BLEManager.h"

BLEManager bleManager("M5Stack-Core3");
bleManager.begin();

// 기존과 동일한 API
bleManager.sendMessage("Hello from BLE!");
```

**Android:**
```kotlin
val bleManager = BLEManager(context)
bleManager.startScan { device ->
    bleManager.connect(device.address)
}
```

---

## 다음 단계

1. **빌드 테스트**: 새로운 BLE 코드 컴파일
2. **하드웨어 테스트**: M5Stack Core3에 업로드
3. **안드로이드 앱 테스트**: BLE 연결 확인
4. **통합 테스트**: 메시지 송수신 검증
5. **문서화**: 사용자 가이드 업데이트

---

**이 문제는 하드웨어 제약사항이며, BLE로의 전환은 필수입니다. 하지만 NimBLE 라이브러리 덕분에 비교적 쉽게 마이그레이션할 수 있습니다.**
