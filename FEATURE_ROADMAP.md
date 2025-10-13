# M5Stack Core3 BLE 마이그레이션 로드맵

## 📋 프로젝트 개요

**목표**: ESP32-S3 하드웨어 제약으로 인해 Bluetooth Classic (SPP)에서 BLE (Bluetooth Low Energy)로 완전 마이그레이션

**배경**: ESP32-S3는 Bluetooth Classic을 하드웨어적으로 지원하지 않으므로 BLE 전환이 필수

---

## ✅ 완료된 작업

### Phase 1: 조사 및 분석 (완료)
- [x] ESP32-S3 블루투스 스펙 조사
- [x] 하드웨어 제약 확인 (Bluetooth Classic 미지원)
- [x] BLE 라이브러리 조사 (NimBLE-Arduino)
- [x] 현재 소스코드 분석
- [x] 마이그레이션 작업량 평가

### Phase 2: ESP32 BLE 구현 (완료)
- [x] platformio.ini에 NimBLE 라이브러리 추가
- [x] BLEManager.h 헤더 파일 작성
  - Nordic UART Service (NUS) 프로토콜 사용
  - 기존 BluetoothManager API 호환 인터페이스
- [x] BLEManager.cpp 구현
  - BLE Server 설정
  - TX/RX Characteristic 구현
  - 연결/해제 콜백
  - 메시지 송수신 로직
- [x] main.cpp 업데이트
  - BLEManager 헤더 include
  - 기존 API 유지 (sendMessage, isConnected 등)

### Phase 3: 문서화 (완료)
- [x] BLUETOOTH_COMPATIBILITY.md 업데이트
  - 문제 원인 상세 설명
  - BLE 전환 가이드
  - 아키텍처 다이어그램
- [x] FEATURE_ROADMAP.md 생성 (이 문서)

---

## 🚧 진행 중인 작업

### Phase 4: 빌드 및 테스트
- [ ] ESP32 코드 컴파일 테스트
- [ ] M5Stack Core3 하드웨어 업로드
- [ ] BLE Advertising 확인
- [ ] 시리얼 모니터로 로그 확인

---

## 📝 남은 작업

### Phase 5: Android BLE 앱 개발
- [ ] Android BLE Scanner 구현
  - BLE 장치 스캔
  - M5Stack-Core3 장치 필터링
  - RSSI 표시
- [ ] Android GATT Client 구현
  - Nordic UART Service 연결
  - TX/RX Characteristic 찾기
  - Notification 구독
- [ ] Android UI 업데이트
  - BLE 연결 버튼
  - 스캔 결과 리스트
  - 연결 상태 표시
- [ ] 메시지 송수신 테스트
  - 안드로이드 → ESP32 (RX Characteristic Write)
  - ESP32 → 안드로이드 (TX Characteristic Notification)

### Phase 6: 통합 테스트
- [ ] 전체 시스템 테스트
  - BLE 연결 안정성 테스트
  - 메시지 송수신 정확도
  - 연결 재시도 로직
  - 에러 핸들링
- [ ] 성능 테스트
  - 메시지 전송 지연 측정
  - 배터리 소모 테스트
  - 연결 범위 테스트
- [ ] LLM 통합 테스트
  - 질문 전송
  - LLM 응답 수신
  - 실시간 스트리밍

### Phase 7: 문서 및 배포
- [ ] 사용자 가이드 작성
  - BLE 연결 방법
  - 안드로이드 앱 설치
  - 트러블슈팅
- [ ] 개발자 가이드 업데이트
  - BLE API 문서
  - 예제 코드
- [ ] README.md 업데이트

---

## 📊 진행률

```
전체 진행률: ████████████░░░░░░░░ 60%

Phase 1: ████████████████████ 100% (완료)
Phase 2: ████████████████████ 100% (완료)
Phase 3: ████████████████████ 100% (완료)
Phase 4: ░░░░░░░░░░░░░░░░░░░░   0% (대기)
Phase 5: ░░░░░░░░░░░░░░░░░░░░   0% (대기)
Phase 6: ░░░░░░░░░░░░░░░░░░░░   0% (대기)
Phase 7: ░░░░░░░░░░░░░░░░░░░░   0% (대기)
```

---

## 🔍 기술 스택

### ESP32 (M5Stack Core3)
- **하드웨어**: ESP32-S3
- **BLE 스택**: NimBLE-Arduino v1.4.2
- **프로토콜**: Nordic UART Service (NUS)
- **프레임워크**: Arduino Framework

### Android 앱
- **언어**: Kotlin
- **BLE API**: Android BLE API (API 21+)
- **라이브러리**: 
  - AndroidX Core
  - Coroutines (비동기 처리)
  - Jetpack Compose (UI)

---

## 📌 중요 사항

### BLE vs Bluetooth Classic 차이점

| 항목 | Bluetooth Classic (SPP) | BLE (NUS) |
|------|------------------------|-----------|
| **프로토콜** | Serial Port Profile | GATT (Generic Attribute) |
| **연결 방식** | `BluetoothSocket.connect()` | `BluetoothGatt.connect()` |
| **데이터 전송** | InputStream/OutputStream | Characteristic Write/Notify |
| **ESP32-S3 지원** | ❌ 미지원 | ✅ 지원 |
| **전력 소모** | 높음 | 낮음 (50% 이하) |
| **연결 속도** | 빠름 | 느림 |
| **데이터 처리량** | 높음 (수 Mbps) | 낮음 (~1 Mbps) |

### Nordic UART Service (NUS)

**Service UUID**: `6E400001-B5A3-F393-E0A9-E50E24DCCA9E`

**Characteristics**:
- **RX** (안드로이드 → ESP32): `6E400002-B5A3-F393-E0A9-E50E24DCCA9E`
  - Property: WRITE
  - 안드로이드가 이 Characteristic에 Write
- **TX** (ESP32 → 안드로이드): `6E400003-B5A3-F393-E0A9-E50E24DCCA9E`
  - Property: NOTIFY
  - ESP32가 이 Characteristic으로 Notify

---

## 🐛 알려진 이슈 및 해결 방법

### 이슈 1: `undefined reference to esp_spp_*` 링커 에러
- **원인**: ESP32-S3가 Bluetooth Classic 미지원
- **해결**: BLE로 전환 (현재 작업)

### 이슈 2: BLE 연결 범위 제한
- **원인**: BLE는 Bluetooth Classic보다 범위가 짧음
- **해결**: 
  - TX Power 최대로 설정
  - 안테나 개선
  - 연결 재시도 로직 구현

### 이슈 3: 메시지 크기 제한
- **원인**: BLE MTU 제한 (기본 23바이트, 최대 512바이트)
- **해결**: 큰 메시지를 여러 패킷으로 분할 전송 (구현 완료)

---

## 📞 참고 자료

- [ESP32-S3 공식 문서](https://docs.espressif.com/projects/esp-idf/en/latest/esp32s3/)
- [NimBLE-Arduino GitHub](https://github.com/h2zero/NimBLE-Arduino)
- [Nordic UART Service 스펙](https://developer.nordicsemi.com/nRF_Connect_SDK/doc/latest/nrf/libraries/bluetooth_services/services/nus.html)
- [Android BLE 가이드](https://developer.android.com/guide/topics/connectivity/bluetooth-le)

---

**최종 업데이트**: 2025-01-12  
**작성자**: M5Stack LLM Project Team  
**버전**: 1.0
