# 개발 환경 구축 가이드 (Development Environment Setup Guide)

## 개요

본 문서는 M5Stack Core3 + LLM Module + Android BLE App 프로젝트의 통합 개발 환경을 구축하는 방법을 자세히 설명합니다. PlatformIO를 중심으로 한 ESP32-S3 개발 환경과 Android Studio를 이용한 BLE 앱 개발 환경을 모두 포함합니다.

## 시스템 요구사항

### 지원 운영체제
- **Linux**: Ubuntu 18.04+, Debian 10+, CentOS 7+, Arch Linux
- **Windows**: Windows 10/11 (64-bit)
- **macOS**: macOS 10.13+

### 최소 하드웨어 요구사항
- **RAM**: 4GB 이상 (8GB 권장)
- **저장공간**: 2GB 이상의 여유 공간
- **USB 포트**: USB-A 또는 USB-C (장치 연결용)
- **인터넷 연결**: 초기 설치 및 라이브러리 다운로드

### 필수 소프트웨어

#### ESP32 개발용
- **Python**: 3.6+ (PlatformIO 요구사항)
- **Git**: 최신 버전 권장
- **시리얼 터미널**: 내장 또는 외부 터미널 프로그램

#### Android 개발용 (선택사항)
- **Java Development Kit (JDK)**: 8 이상
- **Android Studio**: 최신 버전 (BLE 앱 개발시 필요)
- **Android SDK**: API Level 21+ (Android 5.0+)

### 개발 도구 선택 가이드
| 개발 목적 | 권장 도구 | 비고 |
|----------|-----------|------|
| ESP32 펌웨어만 | VS Code + PlatformIO | 가장 일반적 |
| 전체 시스템 | VS Code + Android Studio | BLE 앱 포함 |
| 클라우드 개발 | GitHub Codespaces | 환경 설정 불필요 |

## 1. PlatformIO 설치

### 1.1 PlatformIO Core 설치 (Linux/macOS)

#### 방법 1: 자동 설치 스크립트 (권장)
```bash
# PlatformIO 설치 스크립트 다운로드
curl -fsSL -o get-platformio.py https://raw.githubusercontent.com/platformio/platformio-core-installer/master/get-platformio.py

# Python으로 설치 실행
python3 get-platformio.py

# PATH 환경변수 추가 (bashrc/zshrc에 추가)
echo 'export PATH=$PATH:$HOME/.platformio/penv/bin' >> ~/.bashrc
source ~/.bashrc
```

#### 방법 2: pip를 통한 설치
```bash
# Python pip로 직접 설치
pip install --upgrade platformio

# 설치 확인
pio --version
```

### 1.2 Windows 설치

#### 방법 1: PlatformIO IDE 설치 (추천)
1. **Visual Studio Code** 설치: https://code.visualstudio.com/
2. VSCode 확장 프로그램에서 **"PlatformIO IDE"** 검색 및 설치
3. 자동으로 PlatformIO Core가 함께 설치됨

#### 방법 2: 명령줄 설치
```powershell
# Python이 설치되어 있어야 함
python -m pip install --upgrade platformio

# 설치 확인
pio --version
```

### 1.3 설치 확인
```bash
# PlatformIO 버전 확인
~/.platformio/penv/bin/pio --version

# 플랫폼 목록 확인
~/.platformio/penv/bin/pio platform list

# ESP32 플랫폼 설치 (자동으로 설치되지만 수동 확인)
~/.platformio/penv/bin/pio platform install espressif32
```

## 2. USB 권한 설정 (Linux)

### 2.1 udev 규칙 설치
```bash
# PlatformIO udev 규칙 다운로드 및 설치
curl -fsSL https://raw.githubusercontent.com/platformio/platformio-core/develop/platformio/assets/system/99-platformio-udev.rules | sudo tee /etc/udev/rules.d/99-platformio-udev.rules

# udev 시스템 재시작
sudo udevadm control --reload-rules
sudo udevadm trigger

# 사용자를 dialout 그룹에 추가
sudo usermod -a -G dialout $USER
sudo usermod -a -G plugdev $USER

# 변경사항 적용을 위해 로그아웃 후 재로그인 필요
echo "로그아웃 후 재로그인하거나 시스템을 재부팅하세요."
```

### 2.2 권한 확인
```bash
# 현재 사용자 그룹 확인
groups $USER

# USB 장치 목록 확인
lsusb

# 시리얼 포트 확인
ls -la /dev/tty*
```

## 3. 프로젝트 설정

### 3.1 새 프로젝트 생성
```bash
# 프로젝트 디렉토리 생성
mkdir my-m5cores3-project
cd my-m5cores3-project

# PlatformIO 프로젝트 초기화
~/.platformio/penv/bin/pio project init --board m5stack-cores3 --project-option "framework=arduino"
```

### 3.2 platformio.ini 설정
```ini
; PlatformIO Project Configuration File
[env:m5stack-cores3]
platform = espressif32
board = m5stack-cores3
framework = arduino

; 업로드 및 모니터링 설정
upload_speed = 1500000
monitor_speed = 115200
monitor_filters = 
    time
    log2file

; ESP32-S3 특화 빌드 플래그
build_flags =
    -DESP32S3                           ; ESP32-S3 타겟 정의
    -DBOARD_HAS_PSRAM                   ; PSRAM 사용 활성화
    -mfix-esp32-psram-cache-issue       ; PSRAM 캐시 이슈 수정
    -DCORE_DEBUG_LEVEL=5                ; 최대 디버그 레벨
    -DARDUINO_USB_CDC_ON_BOOT=1         ; USB CDC 활성화
    -DARDUINO_USB_MODE=1                ; USB 모드 설정

; 메모리 최적화 설정
board_build.partitions = huge_app.csv   ; 큰 애플리케이션 파티션
board_build.arduino.memory_type = qio_qspi  ; 메모리 액세스 모드

; 라이브러리 의존성
lib_deps = 
    m5stack/M5Unified@^0.1.6            ; M5Stack 통합 라이브러리
    m5stack/M5Module-LLM                ; LLM Module 드라이버
    bblanchon/ArduinoJson@^7.0.0        ; JSON 처리 라이브러리
    h2zero/NimBLE-Arduino@^1.4.2        ; BLE 통신 라이브러리

; 고급 설정
upload_protocol = esptool               ; 업로드 프로토콜
debug_tool = esp-builtin                ; 디버그 도구
debug_init_break = tbreak setup         ; 디버그 초기 중단점
```

### 3.3 디렉토리 구조
프로젝트 생성 후의 표준 디렉토리 구조:
```
my-m5cores3-project/
├── .pio/                    # PlatformIO 빌드 출력 (자동 생성)
├── .vscode/                 # VSCode 설정 (선택사항)
├── include/                 # 헤더 파일
│   └── README.md
├── lib/                     # 프로젝트 전용 라이브러리
│   └── README.md
├── src/                     # 메인 소스 코드
│   └── main.cpp
├── test/                    # 단위 테스트
│   └── README.md
├── platformio.ini           # 프로젝트 설정
└── .gitignore              # Git 무시 파일
```

## 4. 하드웨어 연결 및 설정

### 4.1 M5Stack Core3 하드웨어 연결
1. **USB-C 케이블**을 사용해 Core3를 PC에 연결
2. **LLM Module**을 Core3의 **Port C**에 연결
   - 물리적 연결: M-Bus 커넥터 사용
   - 통신 핀: GPIO 17 (TX), GPIO 18 (RX)

### 4.2 장치 인식 확인
```bash
# 연결된 PlatformIO 장치 목록
~/.platformio/penv/bin/pio device list

# Linux에서 USB 장치 확인
lsusb | grep -i espressif

# 시리얼 포트 확인 (일반적으로 /dev/ttyUSB0 또는 /dev/ttyACM0)
dmesg | tail -20

# Windows에서 장치 관리자를 통해 COM 포트 확인
```

### 4.3 장치별 연결 문제 해결

#### Linux 연결 이슈
```bash
# 권한 문제 해결
sudo chmod 666 /dev/ttyUSB0  # 임시 해결책

# 영구 해결: udev 규칙 및 그룹 추가 (위에서 설정)
sudo usermod -a -G dialout $USER
```

#### Windows 연결 이슈
1. **CP210x 드라이버** 설치: https://www.silabs.com/developers/usb-to-uart-bridge-vcp-drivers
2. **장치 관리자**에서 "Silicon Labs CP210x USB to UART Bridge" 확인
3. COM 포트 번호 기록 (예: COM3, COM4)

#### macOS 연결 이슈
```bash
# CP210x 드라이버 설치 (Homebrew 사용)
brew install --cask silicon-labs-vcp-driver

# 장치 확인
ls /dev/cu.SLAB_USBtoUART*
```

## 5. 개발 도구 설정

### 5.1 Visual Studio Code 설정 (권장)

#### 필수 확장 프로그램
1. **PlatformIO IDE**: 핵심 개발 환경
2. **C/C++**: Microsoft C/C++ 확장
3. **Better Comments**: 코드 주석 하이라이트
4. **GitLens**: Git 통합 기능

#### VSCode 설정 파일 (.vscode/settings.json)
```json
{
    "C_Cpp.intelliSenseEngine": "Tag Parser",
    "idf.adapterTargetName": "esp32s3",
    "idf.customExtraPaths": "~/.platformio/penv/bin",
    "terminal.integrated.env.linux": {
        "PATH": "~/.platformio/penv/bin:${env:PATH}"
    },
    "files.associations": {
        "*.ino": "cpp",
        "*.h": "c"
    }
}
```

### 5.2 명령줄 도구 설정

#### 편의 스크립트 생성
프로젝트 루트에 다음 스크립트들을 생성:

**build.sh** (빌드 스크립트):
```bash
#!/bin/bash
PIO="$HOME/.platformio/penv/bin/pio"

echo "===== M5Stack Core3 프로젝트 빌드 ====="
$PIO run --environment m5stack-cores3

if [ $? -eq 0 ]; then
    echo "빌드 성공!"
else
    echo "빌드 실패! 에러를 확인하세요."
    exit 1
fi
```

**upload.sh** (업로드 스크립트):
```bash
#!/bin/bash
PIO="$HOME/.platformio/penv/bin/pio"

echo "===== 장치 연결 확인 ====="
$PIO device list

echo "===== 빌드 및 업로드 ====="
$PIO run --target upload --environment m5stack-cores3

if [ $? -eq 0 ]; then
    echo "업로드 성공!"
    read -p "시리얼 모니터를 시작하시겠습니까? (y/n): " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        $PIO device monitor --baud 115200 --filter time
    fi
else
    echo "업로드 실패!"
    exit 1
fi
```

**monitor.sh** (모니터링 스크립트):
```bash
#!/bin/bash
PIO="$HOME/.platformio/penv/bin/pio"

echo "===== 시리얼 모니터 시작 ====="
echo "종료: Ctrl+C"
$PIO device monitor --baud 115200 --filter time --filter log2file
```

**실행 권한 부여:**
```bash
chmod +x build.sh upload.sh monitor.sh
```

## 6. 라이브러리 및 의존성 관리

### 6.1 핵심 라이브러리 설치
```bash
# 프로젝트 디렉토리에서 실행
~/.platformio/penv/bin/pio pkg install

# 특정 라이브러리 수동 설치 (필요시)
~/.platformio/penv/bin/pio pkg install --library "m5stack/M5Unified@^0.1.6"
~/.platformio/penv/bin/pio pkg install --library "m5stack/M5Module-LLM"
~/.platformio/penv/bin/pio pkg install --library "bblanchon/ArduinoJson@^7.0.0"
```

### 6.2 라이브러리 업데이트
```bash
# 모든 라이브러리 업데이트
~/.platformio/penv/bin/pio pkg update

# 특정 라이브러리 업데이트
~/.platformio/penv/bin/pio pkg update --library "m5stack/M5Unified"
```

### 6.3 라이브러리 의존성 확인
```bash
# 설치된 라이브러리 목록
~/.platformio/penv/bin/pio pkg list

# 의존성 트리 확인
~/.platformio/penv/bin/pio pkg list --only-dependencies
```

## 7. 빌드 및 업로드 프로세스

### 7.1 기본 빌드 명령어
```bash
# 기본 빌드
~/.platformio/penv/bin/pio run

# 특정 환경 빌드
~/.platformio/penv/bin/pio run --environment m5stack-cores3

# 상세 로그와 함께 빌드
~/.platformio/penv/bin/pio run --verbose

# 클린 빌드 (이전 빌드 결과 삭제)
~/.platformio/penv/bin/pio run --target clean
~/.platformio/penv/bin/pio run
```

### 7.2 업로드 명령어
```bash
# 기본 업로드 (포트 자동 감지)
~/.platformio/penv/bin/pio run --target upload

# 특정 포트 지정 업로드
~/.platformio/penv/bin/pio run --target upload --upload-port /dev/ttyUSB0

# Windows에서 COM 포트 지정
~/.platformio/penv/bin/pio run --target upload --upload-port COM3

# 빌드 + 업로드 연속 실행
~/.platformio/penv/bin/pio run --target upload --verbose
```

### 7.3 모니터링
```bash
# 기본 시리얼 모니터
~/.platformio/penv/bin/pio device monitor

# 고급 모니터링 (타임스탬프, 로그 저장)
~/.platformio/penv/bin/pio device monitor --filter time --filter log2file

# 특정 포트 및 속도 지정
~/.platformio/penv/bin/pio device monitor --port /dev/ttyUSB0 --baud 115200
```

## 8. 디버깅 환경 설정

### 8.1 시리얼 디버깅
가장 기본적이고 널리 사용되는 디버깅 방법:

```cpp
// main.cpp 디버깅 예제
#include <Arduino.h>
#include <M5Unified.h>

void setup() {
    Serial.begin(115200);
    while (!Serial) delay(10);  // 시리얼 연결 대기
    
    Serial.println("=== 디버깅 시작 ===");
    Serial.printf("ESP32-S3 주파수: %dMHz\n", ESP.getCpuFreqMHz());
    Serial.printf("Free Heap: %d bytes\n", ESP.getFreeHeap());
    Serial.printf("Free PSRAM: %d bytes\n", ESP.getFreePsram());
    
    M5.begin();
    Serial.println("M5Stack 초기화 완료");
}

void loop() {
    // 주기적 상태 출력
    static unsigned long lastPrint = 0;
    if (millis() - lastPrint > 5000) {
        Serial.printf("[%lu] Heap: %d, PSRAM: %d\n", 
                     millis(), ESP.getFreeHeap(), ESP.getFreePsram());
        lastPrint = millis();
    }
    delay(100);
}
```

### 8.2 하드웨어 디버거 설정 (고급)
ESP32-S3는 JTAG 디버깅을 지원합니다:

#### 필요 하드웨어
- **ESP-Prog**: 공식 JTAG 디버거
- **J-Link**: Segger J-Link 프로브
- **FT2232H** 기반 디버거들

#### platformio.ini 디버그 설정
```ini
[env:m5stack-cores3]
platform = espressif32
board = m5stack-cores3
framework = arduino

; 디버깅 설정
debug_tool = esp-prog
debug_init_break = tbreak setup
debug_build_flags = -O0 -g3 -ggdb

; 디버그 포트 설정 (필요시)
debug_port = /dev/ttyUSB1
```

## 9. 문제 해결 가이드

### 9.1 일반적인 문제들

#### "장치를 찾을 수 없음" 에러
```bash
# 해결 방법 1: 권한 확인
sudo chmod 666 /dev/ttyUSB0

# 해결 방법 2: 드라이버 재설치 (Windows)
# 장치 관리자 → USB to UART Bridge → 드라이버 업데이트

# 해결 방법 3: 포트 수동 지정
~/.platformio/penv/bin/pio device list  # 사용 가능한 포트 확인
~/.platformio/penv/bin/pio run --target upload --upload-port /dev/ttyUSB0
```

#### 빌드 에러 해결
```bash
# 캐시 및 빌드 결과 정리
~/.platformio/penv/bin/pio run --target clean

# 라이브러리 의존성 재설치
rm -rf .pio/libdeps
~/.platformio/penv/bin/pio pkg install

# 플랫폼 업데이트
~/.platformio/penv/bin/pio platform update espressif32
```

#### 메모리 부족 에러
```ini
; platformio.ini에 추가
board_build.partitions = huge_app.csv
build_flags = 
    -DBOARD_HAS_PSRAM
    -mfix-esp32-psram-cache-issue
```

### 9.2 LLM Module 연결 문제

#### 연결 확인 코드
```cpp
#include <M5ModuleLLM.h>

M5ModuleLLM module_llm;

void setup() {
    Serial.begin(115200);
    M5.begin();
    
    // Port C 핀 확인
    int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);  // GPIO 18
    int txd = M5.getPin(m5::pin_name_t::port_c_txd);  // GPIO 17
    
    Serial.printf("UART 핀: RX=%d, TX=%d\n", rxd, txd);
    
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);
    module_llm.begin(&Serial2);
    
    // 연결 테스트
    Serial.println("LLM Module 연결 테스트 중...");
    for (int i = 0; i < 10; i++) {
        if (module_llm.checkConnection()) {
            Serial.println("✓ LLM Module 연결 성공!");
            break;
        }
        Serial.printf("연결 시도 %d/10...\n", i + 1);
        delay(1000);
    }
}
```

### 9.3 성능 최적화

#### 컴파일 최적화 설정
```ini
; 릴리즈 빌드용 최적화
build_flags = 
    -Os                    ; 크기 최적화
    -DNDEBUG              ; 디버그 코드 제거
    -ffunction-sections   ; 함수별 섹션 분리
    -fdata-sections       ; 데이터별 섹션 분리

build_unflags = 
    -Os
build_flags = 
    -O2                   ; 속도 최적화 (개발 중에는 -O0 사용)
```

## 10. 개발 워크플로우

### 10.1 권장 개발 순서
1. **환경 설정 확인**: `./build.sh`로 빌드 테스트
2. **하드웨어 테스트**: 기본 예제 업로드 및 동작 확인
3. **기능별 개발**: 모듈 단위로 구현 및 테스트
4. **통합 테스트**: 전체 시스템 동작 확인
5. **최적화**: 성능 및 메모리 사용량 최적화

### 10.2 코드 관리
```bash
# Git 저장소 초기화 (선택사항)
git init
git add .
git commit -m "Initial PlatformIO project setup"

# .gitignore에 추가할 항목들
echo ".pio/" >> .gitignore
echo "build/" >> .gitignore
echo "*.log" >> .gitignore
```

### 10.3 자동화 스크립트
프로젝트 루트에 **Makefile** 생성:
```makefile
PIO = ~/.platformio/penv/bin/pio

.PHONY: build upload monitor clean setup

build:
	$(PIO) run

upload: build
	$(PIO) run --target upload

monitor:
	$(PIO) device monitor --filter time

clean:
	$(PIO) run --target clean

setup:
	$(PIO) pkg install
	chmod +x *.sh

test: upload monitor

all: clean build upload monitor
```

사용법:
```bash
make build    # 빌드만
make upload   # 빌드 + 업로드
make monitor  # 모니터링
make test     # 업로드 + 모니터링
make all      # 전체 프로세스
```

## 10. Android BLE 앱 개발 환경 (선택사항)

### 10.1 Android Studio 설치

#### 시스템 요구사항
- **OS**: Windows 10/11, macOS 10.14+, Ubuntu 18.04+
- **RAM**: 8GB 이상 권장
- **저장공간**: 4GB 이상 여유 공간
- **JDK**: OpenJDK 11 이상

#### 설치 과정
```bash
# Ubuntu에서 Android Studio 설치
sudo snap install android-studio --classic

# 또는 다운로드 링크에서 직접 설치
# https://developer.android.com/studio
```

### 10.2 Android 프로젝트 설정

#### 기존 프로젝트 임포트
```bash
# 기존 Android BLE 앱 프로젝트로 이동
cd /home/siusiu/PlatformIO1/android-app

# Android Studio에서 이 폴더를 열기
# File → Open → android-app 폴더 선택
```

#### 주요 설정 파일
- **build.gradle.kts**: 프로젝트 빌드 설정
- **local.properties**: SDK 경로 설정
- **AndroidManifest.xml**: 권한 및 앱 설정

#### 필수 권한 (이미 설정됨)
```xml
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.BLUETOOTH_SCAN" />
<uses-permission android:name="android.permission.BLUETOOTH_ADVERTISE" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
```

### 10.3 Android 빌드 및 배포

#### 명령줄 빌드
```bash
cd android-app
./gradlew assembleDebug    # 디버그 빌드
./gradlew assembleRelease  # 릴리즈 빌드
```

#### APK 생성 위치
```bash
# 빌드 결과 확인
ls -la app/build/outputs/apk/debug/app-debug.apk
ls -la app/build/outputs/apk/release/app-release.apk
```

#### 디바이스 설치
```bash
# ADB로 직접 설치
adb install app/build/outputs/apk/debug/app-debug.apk

# 연결된 디바이스 확인
adb devices
```

### 10.4 통합 개발 워크플로우

#### 전체 시스템 테스트 절차
1. **ESP32 펌웨어 업로드**
   ```bash
   cd /home/siusiu/PlatformIO1
   ~/.platformio/penv/bin/pio run --target upload
   ```

2. **Android 앱 빌드 및 설치**
   ```bash
   cd android-app
   ./gradlew assembleDebug
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

3. **BLE 연결 테스트**
   ```bash
   # 시리얼 모니터로 M5Stack 로그 확인
   ~/.platformio/penv/bin/pio device monitor --baud 115200
   
   # Android 로그 모니터링
   adb logcat | grep -i ble
   ```

#### 개발 스크립트 통합
**test-system.sh** (전체 시스템 테스트):
```bash
#!/bin/bash
set -e

echo "=== M5Stack Core3 + Android BLE 통합 테스트 ==="

# 1. ESP32 빌드 및 업로드
echo "[1/4] ESP32 펌웨어 빌드 중..."
~/.platformio/penv/bin/pio run --environment m5stack-cores3

echo "[2/4] ESP32 펌웨어 업로드 중..."
~/.platformio/penv/bin/pio run --target upload --environment m5stack-cores3

# 2. Android 앱 빌드
echo "[3/4] Android 앱 빌드 중..."
cd android-app
./gradlew assembleDebug

# 3. Android 앱 설치
echo "[4/4] Android 앱 설치 중..."
adb install -r app/build/outputs/apk/debug/app-debug.apk

echo "✅ 통합 테스트 완료!"
echo "📱 스마트폰에서 'M5Stack BLE' 앱을 실행하여 연결 테스트를 진행하세요."
```

## 11. BLE 통신 디버깅 도구

### 11.1 ESP32 BLE 모니터링
```cpp
// BLE 연결 상태 확인 코드
void printBLEStatus() {
    Serial.println("=== BLE 상태 정보 ===");
    Serial.printf("Device Name: %s\n", "M5Stack-Core3");
    Serial.printf("Service UUID: %s\n", "6E400001-B5A3-F393-E0A9-E50E24DCCA9E");
    Serial.printf("Connected Clients: %d\n", pServer->getConnectedCount());
    Serial.printf("Free Heap: %d bytes\n", ESP.getFreeHeap());
}
```

### 11.2 Android BLE 디버깅
```bash
# Android BLE 관련 로그 필터링
adb logcat | grep -E "(BLE|GATT|Bluetooth)"

# 특정 패키지 로그만 보기
adb logcat | grep com.example.m5stackble
```

### 11.3 BLE 분석 도구
- **nRF Connect**: 범용 BLE 스캐너/테스터
- **BLE Scanner**: 간단한 BLE 장치 스캐닝
- **Wireshark**: 고급 BLE 프로토콜 분석

---

**문서 버전**: 2.0  
**최종 수정**: 2025-01-13  
**작성자**: 개발팀  
**주요 변경사항**: BLE 통신 및 Android 개발 환경 추가

**다음 단계**: [모듈/기능 명세서](./03_module_function_specification.md) 참조
