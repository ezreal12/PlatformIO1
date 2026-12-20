# M5Stack Core3 + LLM Module / BLE 프로젝트

Last updated: 2026-12-20

M5Stack Core3(ESP32-S3) 펌웨어와 LLM Module, BLE(Nordic UART Service) 통신, Android 앱을 함께 관리하는 PlatformIO 기반 프로젝트입니다.

## 주요 기능 및 구성

- **PlatformIO 펌웨어** (`platformio.ini`, `src/`, `include/`)
  - Board: `m5stack-cores3`, Platform: `espressif32`, Framework: `arduino`
  - 라이브러리: `M5Unified`, `M5Module-LLM`, `ArduinoJson`, `NimBLE-Arduino`, `M5Stack-Avatar`
  - 현재 `src/main.cpp`: M5Stack-Avatar 기본 테스트 예제입니다. 화면에 Avatar를 표시하고 `BtnA` → `Happy`, `BtnB` → `Sad`, `BtnC` → `Neutral`로 표정을 바꾸며, 10초마다 Free Heap을 시리얼로 출력합니다.
- **BLE 통신** (`include/BLEManager.h`, `src/BLEManager.cpp`)
  - Nordic UART Service(NUS) 기반 BLE 매니저입니다.
  - Service UUID: `6E400001-B5A3-F393-E0A9-E50E24DCCA9E`
  - RX Characteristic: `6E400002-B5A3-F393-E0A9-E50E24DCCA9E` (Android → ESP32)
  - TX Characteristic: `6E400003-B5A3-F393-E0A9-E50E24DCCA9E` (ESP32 → Android)
  - `src/main.cpp.backup_20251013_224251`에는 `BLEManager`를 사용해 1초마다 시간을 전송하고 Android 메시지를 화면에 표시하는 BLE Time & Chat 예제가 남아 있습니다. 현재 `src/main.cpp`는 이 예제가 아닌 Avatar 테스트입니다.
- **Android BLE 앱** (`android-app/`)
  - Kotlin + Jetpack Compose 기반 앱입니다.
  - `M5Stack-Core3` BLE 장치 스캔, NUS 연결, 메시지 송수신 채팅 UI를 구현합니다.
  - `minSdk 21`, `targetSdk 34`, `compileSdk 34`
- **초기 Android 앱** (`android/`)
  - `BluetoothManager` 기반의 초기 Android 앱입니다. (`com.m5stack.llmassistant`, `minSdk 26`, `targetSdk 34`)
  - ESP32-S3는 Bluetooth Classic을 지원하지 않으므로, BLE 전환 배경과 마이그레이션 내용은 `BLUETOOTH_COMPATIBILITY.md`, `BLE_MIGRATION_SUMMARY.md`, `docs/ANDROID_BLE_GUIDE.md`를 참고하세요.
- **문서** (`docs/`)
  - 아키텍처, 개발 환경, 기능 명세, 테스트, 트러블슈팅, Android BLE/빌드/디버깅 가이드 및 LLM/GGUF 조사 보고서가 포함되어 있습니다.
- **편의 스크립트**
  - `upload.sh`: 포트 확인 → 빌드 → 업로드 → 선택적 시리얼 모니터
  - `monitor.sh`: 115200 baud, 타임스탬프 필터로 시리얼 모니터 실행

## 사용법

### PlatformIO 빌드 / 업로드 / 모니터

```bash
~/.platformio/penv/bin/pio run
~/.platformio/penv/bin/pio run --target upload
~/.platformio/penv/bin/pio device monitor
```

포트 확인:

```bash
~/.platformio/penv/bin/pio device list
```

편의 스크립트 사용:

```bash
./upload.sh
./monitor.sh
```

### Android 앱 빌드

Android Studio에서 `android-app/` 폴더를 열어 빌드하거나, 명령줄에서 실행합니다.

```bash
cd android-app
./gradlew assembleDebug
```

## 저장소 구조

```text
PlatformIO1/
├── platformio.ini                  # PlatformIO 환경 및 라이브러리 설정
├── src/
│   ├── main.cpp                    # 현재 진입점: M5Stack-Avatar 기본 테스트
│   ├── main.cpp.backup_20251013_224251  # BLE Time & Chat 예제 백업
│   ├── BLEManager.cpp              # BLE(NUS) 매니저 구현
│   └── BluetoothManager.cpp
├── include/
│   ├── BLEManager.h                # BLE(NUS) 매니저 헤더
│   └── BluetoothManager.h
├── android-app/                    # Kotlin + Jetpack Compose BLE Android 앱
├── android/                        # 초기 BluetoothManager 기반 Android 앱
├── docs/                           # 설계·개발·테스트·트러블슈팅 문서
├── upload.sh                       # 빌드/업로드 스크립트
├── monitor.sh                      # 시리얼 모니터 스크립트
├── get-platformio.py
├── FEATURE_ROADMAP.md
├── BLE_MIGRATION_SUMMARY.md
├── BLUETOOTH_COMPATIBILITY.md
└── ANDROID_APP_SUMMARY.md
```

## 요구사항 및 주의사항

- **하드웨어**: M5Stack Core3(ESP32-S3), USB-C 케이블. LLM Module 관련 기능은 LLM Module이 연결되어 있어야 합니다.
- **플랫폼**: PlatformIO Core와 Python이 필요합니다. `upload.sh`, `monitor.sh`는 bash 스크립트이며 `$HOME/.platformio/penv/bin/pio` 경로를 사용합니다.
- **USB 시리얼 권한**: Linux에서는 udev 규칙 설치 및 사용자를 `dialout` 등 시리얼 권한 그룹에 추가해야 할 수 있습니다. 포트는 보통 `/dev/ttyUSB0` 또는 `/dev/ttyACM0`으로 인식됩니다.
- **모니터 설정**: `platformio.ini`에 `monitor_speed = 115200`, `monitor_filters = time`이 설정되어 있습니다.
- **Android 앱**: `android-app/`은 Android Studio Hedgehog(2023.1.1)+, JDK 11+, Kotlin 1.9.20+ 환경을 안내하며, BLE 스캔/연결을 위해 Bluetooth 및 위치 권한을 요청합니다. 실제 빌드 설정은 `android-app/app/build.gradle.kts`를 기준으로 확인하세요.
- **현재 코드 상태**: `src/main.cpp`는 Avatar 표정 테스트 예제입니다. BLE/LLM 연동 코드는 `BLEManager`와 백업 파일, 문서에 존재하므로 실행 전 어느 진입점을 사용할지 확인해야 합니다.
- `docs/`의 일부 문서는 설계 및 조사 내용을 포함하므로, 실제 구현 상태는 소스 코드와 설정 파일을 기준으로 확인하세요.
