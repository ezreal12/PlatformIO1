# 아키텍처 명세서 (Architecture Specification)

## 프로젝트 개요

본 프로젝트는 M5Stack Core3와 LLM Module을 결합한 오프라인 AI 어시스턴트 시스템입니다. ESP32-S3 기반의 메인 컨트롤러와 AX630C NPU를 탑재한 LLM Module을 UART 통신으로 연결하여 지능형 인터랙션을 제공합니다. **현재 BLE (Bluetooth Low Energy)를 통한 Android 앱 연동 기능이 구현되어 있습니다.**

## 시스템 아키텍처

### 전체 시스템 구조

```
┌─────────────────────────────────────────────────────────────────┐
│              M5Stack Core3 + LLM Module + Android App           │
├─────────────────────────────────────────────────────────────────┤
│  ┌─────────────────┐  UART   ┌─────────────────────────────┐     │
│  │   M5Stack       │◄────────┤        LLM Module          │     │
│  │   Core3         │         │      (AX630C NPU)          │     │
│  │  (ESP32-S3)     │ Serial2 │                             │     │
│  └─────────────────┘         └─────────────────────────────┘     │
│         │                                   │                   │
│         │ BLE (NUS)                         │                   │
│         ▼                                   ▼                   │
│  ┌─────────────────┐                ┌─────────────────────────┐   │
│  │ Android App     │                │   AI Processing         │   │
│  │ - BLE Scanner   │                │ - KWS (Wake Word)       │   │
│  │ - Message UI    │                │ - ASR (Speech Recognition)│   │
│  │ - Real-time Chat│                │ - LLM (Language Model)  │   │
│  └─────────────────┘                │ - TTS (Text-to-Speech) │   │
│         │                          └─────────────────────────┘   │
│         ▼                                   │                   │
│  ┌─────────────────┐                ┌─────────────────────────┐   │
│  │ Local Interface │                │   Display & Audio       │   │
│  │ - 터치스크린      │                │ - 2.0" IPS Display      │   │
│  │ - 버튼 (A,B,C)   │                │ - Dual Microphones     │   │
│  │ - Status LEDs   │                │ - Speaker & Amplifier  │   │
│  └─────────────────┘                └─────────────────────────┘   │
└─────────────────────────────────────────────────────────────────┘
```

## 하드웨어 구성 요소

### 1. M5Stack Core3 (메인 컨트롤러)

#### 1.1 프로세서 사양
- **MCU**: ESP32-S3 (Dual-core Xtensa LX7 @ 240MHz)
- **메모리**: 
  - SRAM: 320KB + 8MB PSRAM
  - Flash: 16MB
- **연결성**: Wi-Fi, Bluetooth 5.0 (BLE Only - ESP32-S3 제약)

#### 1.2 주요 컴포넌트
| 컴포넌트 | 모델 | 기능 | 인터페이스 |
|---------|------|------|-----------|
| 디스플레이 | 2.0" IPS | 320×240 터치스크린 | SPI |
| 카메라 | GC0308 | 0.3MP 이미지 센서 | I2C |
| 근접센서 | LTR-553ALS-WA | 근접/조도 감지 | I2C |
| 6축 IMU | BMI270 | 가속도계/자이로스코프 | I2C |
| 지자기센서 | BMM150 | 3축 자기 센서 | I2C |
| RTC | BM8563 | 실시간 클록 | I2C |
| 전원관리 | AXP2101 | 배터리/전원 관리 | I2C |
| 오디오 앰프 | AW88298 | 16비트 I2S 앰프 | I2S |
| 오디오 코덱 | ES7210 | 듀얼 마이크 입력 | I2S |
| I/O 확장 | AW9523B | GPIO 확장기 | I2C |

#### 1.3 핀맵 및 인터페이스

**Port C (LLM Module 연결용)**
- GPIO 17: TX (Core3 → LLM Module)
- GPIO 18: RX (Core3 ← LLM Module)
- 통신 속도: 115200 baud

**주요 GPIO 할당**
```
GPIO 0-7   : 내부 시스템 용도
GPIO 8-15  : 주변장치 I2C/SPI
GPIO 16-21 : Port A, B, C 인터페이스
GPIO 35-48 : LCD, 터치, 오디오
```

### 2. LLM Module (AI 처리 유닛)

#### 2.1 프로세서 사양
- **SOC**: AiXin AX630C
- **CPU**: Dual-core Cortex-A53 @ 1.2GHz
- **NPU**: 3.2 TOPS @INT8 (Transformer 모델 네이티브 지원)
- **메모리**: 4GB LPDDR4 (1GB 사용자용 + 3GB 하드웨어 가속용)
- **저장소**: 32GB eMMC

#### 2.2 AI 기능 모듈
| 기능 | 설명 | 성능 |
|------|------|------|
| KWS | 키워드 웨이크 감지 | 실시간 감지 |
| ASR | 음성 인식 | 오프라인 처리 |
| LLM | 대형 언어 모델 | Qwen2.5-0.5B 사전 탑재 |
| TTS | 텍스트 음성 변환 | 자연스러운 음성 합성 |

#### 2.3 모델 지원 현황
- **현재 지원**: Qwen2.5-0.5B
- **향후 지원 예정**: 
  - Qwen2.5-1.5B
  - Llama3.2-1B
  - InternVL2-1B
  - CLIP, YoloWorld (비전 모델)
  - DepthAnything, SegmentAnything

## 소프트웨어 아키텍처

### 1. 시스템 스택

```
┌─────────────────────────────────────────────────────┐
│                Application Layer                     │
├─────────────────────────────────────────────────────┤
│              M5Unified Library                      │
├─────────────────────────────────────────────────────┤
│          M5Module-LLM Arduino Library               │
├─────────────────────────────────────────────────────┤
│              Arduino Framework                      │
├─────────────────────────────────────────────────────┤
│                ESP-IDF (FreeRTOS)                  │ 
├─────────────────────────────────────────────────────┤
│               Hardware Abstraction                  │
└─────────────────────────────────────────────────────┘

      Core3 (ESP32-S3)          LLM Module (AX630C)
┌─────────────────────────┐    ┌─────────────────────────┐
│      Application        │    │     StackFlow           │
├─────────────────────────┤    ├─────────────────────────┤
│    Arduino Framework    │    │   AI Model Runtime     │
├─────────────────────────┤    ├─────────────────────────┤
│       ESP-IDF           │    │      Ubuntu System      │
├─────────────────────────┤    ├─────────────────────────┤
│      ESP32-S3 HAL       │    │       AX630C HAL        │
└─────────────────────────┘    └─────────────────────────┘
```

### 2. 통신 프로토콜

#### 2.1 UART 통신 사양 (Core3 ↔ LLM Module)
- **인터페이스**: Serial2 (ESP32-S3 UART2)
- **통신 속도**: 115200 baud
- **데이터 형식**: 8N1 (8bit, No parity, 1 stop bit)
- **핀 연결**: 
  - Core3 TX (GPIO17) ↔ LLM RX
  - Core3 RX (GPIO18) ↔ LLM TX

#### 2.2 BLE 통신 사양 (Core3 ↔ Android App)
- **프로토콜**: Nordic UART Service (NUS)
- **Service UUID**: `6E400001-B5A3-F393-E0A9-E50E24DCCA9E`
- **RX Characteristic**: `6E400002-B5A3-F393-E0A9-E50E24DCCA9E` (Android → Core3)
- **TX Characteristic**: `6E400003-B5A3-F393-E0A9-E50E24DCCA9E` (Core3 → Android)
- **MTU**: 최대 512바이트 (큰 메시지는 자동 분할 전송)
- **라이브러리**: NimBLE-Arduino v1.4.2

#### 2.3 LLM 명령 프로토콜
LLM Module은 JSON 기반 명령어 시스템을 사용합니다:

```json
{
  "command": "llm.setup",
  "params": {}
}
```

주요 명령어:
- `sys.reset`: 시스템 재시작
- `llm.setup`: LLM 초기화 및 작업 ID 생성
- `llm.inference`: 추론 요청
- `kws.start`: 웨이크워드 감지 시작
- `asr.start`: 음성 인식 시작
- `tts.synthesis`: 텍스트 음성 변환

### 3. 메모리 관리

#### 3.1 Core3 메모리 배치
```
ESP32-S3 메모리 맵:
┌─────────────────┐ 0x40000000
│   Code Memory    │ (Flash 매핑)
├─────────────────┤ 0x3FC00000  
│   SRAM (320KB)   │ (스택, 힙, 글로벌 변수)
├─────────────────┤ 0x3F800000
│   PSRAM (8MB)    │ (대용량 버퍼, 이미지 데이터)
└─────────────────┘
```

#### 3.2 LLM Module 메모리 배치
```
AX630C 메모리 맵:
┌─────────────────┐
│  사용자 영역     │ 1GB (애플리케이션, 모델 로딩)
│  (User Space)   │
├─────────────────┤
│  하드웨어 가속   │ 3GB (NPU 전용, 모델 추론)
│  (HW Accel)     │
└─────────────────┘ 4GB LPDDR4 Total
```

## 개발 환경 및 도구체인

### 1. 개발 플랫폼
- **주 플랫폼**: PlatformIO (권장)
- **대안**: Arduino IDE, ESP-IDF
- **빌드 시스템**: PlatformIO Build System
- **디버깅**: Serial Monitor, GDB (ESP32-S3)

### 2. 라이브러리 의존성
```ini
lib_deps =
    m5stack/M5Unified@^0.1.6      ; M5Stack 통합 라이브러리
    m5stack/M5Module-LLM          ; LLM Module 드라이버
    bblanchon/ArduinoJson@^7.0.0  ; JSON 파싱
    h2zero/NimBLE-Arduino@^1.4.2  ; BLE 통신 라이브러리
```

### 3. 빌드 설정
```ini
[env:m5stack-cores3]
platform = espressif32
board = m5stack-cores3
framework = arduino
build_flags =
    -DESP32S3                     ; ESP32-S3 타겟
    -DBOARD_HAS_PSRAM            ; PSRAM 사용
    -mfix-esp32-psram-cache-issue ; PSRAM 캐시 이슈 수정
    -DCORE_DEBUG_LEVEL=5          ; 디버그 레벨
```

## 전력 관리

### 1. 전력 소비 분석
| 컴포넌트 | 동작 모드 | 소비 전력 |
|----------|-----------|-----------|
| ESP32-S3 | Active | ~150mA @ 240MHz |
| ESP32-S3 | Light Sleep | ~2-3mA |
| ESP32-S3 | Deep Sleep | ~10μA |
| LLM Module | AI 추론 중 | ~1.5W |
| LLM Module | Idle | ~500mA |
| 디스플레이 | On | ~50mA |
| 오디오 시스템 | Active | ~200mA |

### 2. 배터리 관리
- **배터리**: 500mAh Li-ion
- **충전**: USB-C (5V)
- **전원 관리**: AXP2101 PMU
- **예상 동작 시간**: 
  - 연속 AI 대화: ~2-3시간
  - 대기 모드: ~8-12시간

## 확장성 및 모듈성

### 1. 하드웨어 확장
- **M5Stack 에코시스템**: 200+ 모듈 호환
- **Grove 인터페이스**: 센서 및 액추에이터 연결
- **DIN Rail 마운팅**: 산업용 설치 지원

### 2. 소프트웨어 확장
- **Arduino 에코시스템**: 수천 개의 라이브러리 지원
- **ESP-IDF**: 네이티브 ESP32 개발
- **StackFlow**: LLM Module 전용 AI 프레임워크

### 3. 통신 인터페이스
- **내장**: Wi-Fi, BLE (Bluetooth Low Energy)
- **유선**: UART, I2C, SPI, GPIO
- **모바일 연동**: Android BLE App (Nordic UART Service)
- **확장 가능**: LoRa, Zigbee, Ethernet (모듈 추가)
- **제약 사항**: ESP32-S3는 Bluetooth Classic 미지원

## 보안 고려사항

### 1. 데이터 보안
- **오프라인 처리**: 모든 AI 추론은 로컬에서 처리
- **데이터 격리**: 민감한 데이터는 장치 내부에서만 처리
- **암호화**: Wi-Fi 통신 시 WPA3 지원

### 2. 펌웨어 보안
- **보안 부팅**: ESP32-S3 Secure Boot 지원
- **플래시 암호화**: 코드 및 데이터 암호화 가능
- **OTA 업데이트**: 서명 검증을 통한 안전한 업데이트

## 성능 벤치마크

### 1. AI 추론 성능
- **언어 모델**: Qwen2.5-0.5B
- **추론 속도**: ~50 tokens/second
- **응답 지연**: < 500ms (일반적인 질문)
- **동시 모델**: 최대 3개 모델 병렬 로드 가능

### 2. 시스템 성능
- **부팅 시간**: ~3-5초
- **LLM 초기화**: ~2-3초
- **메모리 사용량**: 
  - ESP32-S3: ~150KB (기본 앱)
  - LLM Module: ~800MB (모델 로딩)

## 버전 히스토리 및 로드맵

### 현재 버전 (2025-01-13 기준)
- **하드웨어**: Core3 v1.0, LLM Module v1.0
- **펌웨어**: 
  - M5Unified v0.1.6
  - M5Module-LLM (최신)
  - NimBLE-Arduino v1.4.2
  - BLE 통신 구현 완료
- **Android 앱**: 
  - BLE Scanner & GATT Client 구현
  - Real-time 메시지 교환 기능
  - 패키지명: com.example.m5stackble
- **개발 상태**: 
  - ✅ ESP32-S3 BLE 구현 완료
  - ✅ Android BLE 앱 구현 완료
  - ✅ LLM 통합 및 실시간 통신 테스트 완료

### 개발 완료 기능
- **BLE 마이그레이션**: Bluetooth Classic → BLE 전환 (ESP32-S3 제약 해결)
- **Nordic UART Service**: 표준 BLE 프로토콜 구현
- **Cross-platform**: M5Stack ↔ Android 실시간 통신
- **메시지 분할**: MTU 제한을 고려한 대용량 메시지 처리

### 향후 계획
- **Q1 2025**: iOS 앱 개발 (Swift/SwiftUI)
- **Q2 2025**: 비전-언어 모델 (VLM) 지원
- **Q3 2025**: 음성 인터페이스 통합 (ASR/TTS)
- **Q4 2025**: 멀티모달 AI 어시스턴트

---

**문서 버전**: 2.0  
**최종 수정**: 2025-01-13  
**작성자**: AI 개발팀  
**주요 변경사항**: BLE 통신 및 Android 앱 통합 반영  
