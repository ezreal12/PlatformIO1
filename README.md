# M5Stack Core3 + LLM Module 개발 환경

M5Stack Core3와 LLM Module을 결합한 LLM 응용 프로그램 개발 환경입니다.

## 하드웨어 구성

- **M5Stack Core3**: ESP32-S3 기반 메인 컨트롤러
  - 프로세서: ESP32-S3 (듀얼코어 Xtensa LX7, 240MHz)
  - RAM: 320KB + PSRAM
  - Flash: 16MB
  - 디스플레이: 터치스크린 LCD

- **LLM Module**: 오프라인 LLM 추론 모듈
  - 프로세서: AX630C (듀얼 Cortex-A53 1.2GHz)
  - NPU: 3.2 TOPS @INT8
  - 메모리: 4GB LPDDR4 (1GB 사용자용 + 3GB 하드웨어 가속용)
  - 저장소: 32GB eMMC
  - 기능: KWS (웨이크워드), ASR (음성인식), LLM, TTS
  - 통신: UART (Serial2)로 Core3와 연결

## 개발 환경 구성 내역

### 1. PlatformIO 설치

```bash
# PlatformIO Core 설치
curl -fsSL -o get-platformio.py https://raw.githubusercontent.com/platformio/platformio-core-installer/master/get-platformio.py
python3 get-platformio.py

# PATH 설정 (bashrc에 추가됨)
export PATH=$PATH:$HOME/.platformio/penv/bin
```

### 2. USB 권한 설정 (udev rules)

```bash
# udev 규칙 설치
curl -fsSL https://raw.githubusercontent.com/platformio/platformio-core/develop/platformio/assets/system/99-platformio-udev.rules | sudo tee /etc/udev/rules.d/99-platformio-udev.rules

# udev 재시작
sudo udevadm control --reload-rules
sudo udevadm trigger
```

### 3. 프로젝트 구성

**platformio.ini** 주요 설정:
- Board: `m5stack-cores3`
- Platform: `espressif32`
- Framework: `arduino`
- 라이브러리:
  - M5Unified (M5Stack 통합 라이브러리)
  - M5Module-LLM (LLM Module 드라이버)
  - ArduinoJson (JSON 처리)

### 4. 하드웨어 연결

M5Stack Core3의 **Port C**를 사용하여 LLM Module과 UART 통신:
- RX: GPIO 18
- TX: GPIO 17
- Baud Rate: 115200

## 프로젝트 빌드 및 업로드

### 1. 프로젝트 빌드

기본 빌드:
```bash
cd /home/siusiu/PlatformIO1
~/.platformio/penv/bin/pio run
```

상세 로그와 함께 빌드 (권장):
```bash
~/.platformio/penv/bin/pio run --verbose
```

### 2. M5Stack Core3 USB 연결

1. M5Stack Core3의 USB-C 포트를 PC에 연결
2. 장치가 인식되었는지 확인:

```bash
~/.platformio/penv/bin/pio device list
```

보통 `/dev/ttyUSB0` 또는 `/dev/ttyACM0`로 인식됩니다.

### 3. 프로그램 업로드

기본 업로드:
```bash
# 자동 포트 감지
~/.platformio/penv/bin/pio run --target upload

# 또는 포트 지정
~/.platformio/penv/bin/pio run --target upload --upload-port /dev/ttyUSB0
```

상세 로그와 함께 업로드:
```bash
~/.platformio/penv/bin/pio run --target upload --verbose
```

### 4. 시리얼 모니터 실행

기본 모니터링:
```bash
~/.platformio/penv/bin/pio device monitor
```

고급 모니터링 옵션:
```bash
# 타임스탬프와 함께 모니터링
~/.platformio/penv/bin/pio device monitor --filter time

# 로그 파일에 저장하며 모니터링
~/.platformio/penv/bin/pio device monitor --filter time --filter log2file

# 특정 포트 지정
~/.platformio/penv/bin/pio device monitor --port /dev/ttyUSB0 --baud 115200
```

### 5. 편의 스크립트 사용

프로젝트 루트에 포함된 스크립트들을 사용할 수 있습니다:

```bash
# 자동 빌드 및 업로드 (시리얼 모니터 옵션 포함)
./upload.sh

# 시리얼 모니터만 실행
./monitor.sh
```

## 🔍 실시간 로그 및 모니터링 가이드

PlatformIO는 개발 과정의 모든 단계에서 실시간으로 로그를 확인할 수 있는 강력한 기능을 제공합니다.

### 📊 빌드 과정 실시간 모니터링

#### 1. 기본 빌드 로그
```bash
~/.platformio/penv/bin/pio run
```

**출력 예시:**
```
Processing m5stack-cores3 (platform: espressif32; board: m5stack-cores3; framework: arduino)
Verbose mode can be enabled via `-v, --verbose` option
CONFIGURATION: https://docs.platformio.org/page/boards/espressif32/m5stack-cores3.html
PLATFORM: Espressif 32 (6.12.0) > M5Stack CoreS3
HARDWARE: ESP32S3 240MHz, 320KB RAM, 16MB Flash
DEBUG: Current (esp-builtin) External (cmsis-dap, esp-bridge, esp-prog, iot-bus-jtag, jlink, minimodule, olimex-arm-usb-ocd, olimex-arm-usb-ocd-h, olimex-arm-usb-tiny-h, olimex-jtag-tiny, tumpa)
PACKAGES: 
 - framework-arduinoespressif32 @ 3.20017.241212+sha.dcc1105b 
 - tool-esptoolpy @ 2.40900.250804 
 - toolchain-xtensa-esp32s3 @ 8.4.0+2021r2-patch5
Dependency Graph
|-- M5Unified @ 0.1.6
|-- M5Module-LLM @ 1.0.4
|-- ArduinoJson @ 7.0.4
Building in RELEASE mode
Compiling .pio/build/m5stack-cores3/src/main.cpp.o
Linking .pio/build/m5stack-cores3/firmware.elf
RAM:   [=         ]   6.8% (used 22376 bytes from 327680 bytes)
Flash: [=         ]   7.7% (used 504165 bytes from 6553600 bytes)
Building .pio/build/m5stack-cores3/firmware.bin
========================= [SUCCESS] Took 15.23 seconds =========================
```

#### 2. 상세 빌드 로그 (권장)
```bash
~/.platformio/penv/bin/pio run --verbose
```

**추가로 표시되는 정보:**
- 각 파일의 컴파일 명령어
- 라이브러리 의존성 해결 과정
- 링커 명령어 및 옵션
- 메모리 사용량 상세 분석
- 컴파일러 경고 및 최적화 정보

#### 3. 클린 빌드로 전체 과정 확인
```bash
# 이전 빌드 결과 삭제 후 재빌드
~/.platformio/penv/bin/pio run --target clean
~/.platformio/penv/bin/pio run --verbose
```

### 📡 업로드 과정 실시간 모니터링

#### 1. 기본 업로드
```bash
~/.platformio/penv/bin/pio run --target upload
```

**출력 예시:**
```
Configuring upload protocol...
AVAILABLE: cmsis-dap, esp-bridge, esp-builtin, esp-prog, espota, esptool, iot-bus-jtag, jlink, minimodule, olimex-arm-usb-ocd, olimex-arm-usb-ocd-h, olimex-arm-usb-tiny-h, olimex-jtag-tiny, tumpa
CURRENT: upload_protocol = esptool
Looking for upload port...
Auto-detected: /dev/ttyUSB0
Uploading .pio/build/m5stack-cores3/firmware.bin
esptool.py v4.9.0
Serial port /dev/ttyUSB0
Connecting....
Chip is ESP32-S3 (revision v0.2)
Features: WiFi, BLE, Embedded PSRAM 8MB (AP_3v3)
Crystal is 40MHz
MAC: 84:fc:e6:01:23:45
Uploading stub...
Running stub...
Stub running...
Configuring flash size...
Flash will be erased from 0x00000000 to 0x00003fff...
Flash will be erased from 0x00008000 to 0x00008fff...
Flash will be erased from 0x0000e000 to 0x0000ffff...
Flash will be erased from 0x00010000 to 0x0007bfff...
Compressed 15856 bytes to 11058...
Writing at 0x00000000... (100 %)
Wrote 15856 bytes (11058 compressed) at 0x00000000 in 0.3 seconds (effective 427.3 kbit/s)...
Hash of data verified.
Compressed 3072 bytes to 144...
Writing at 0x00008000... (100 %)
Wrote 3072 bytes (144 compressed) at 0x00008000 in 0.0 seconds (effective 1536.0 kbit/s)...
Hash of data verified.
Compressed 8192 bytes to 47...
Writing at 0x0000e000... (100 %)
Wrote 8192 bytes (47 compressed) at 0x0000e000 in 0.1 seconds (effective 655.4 kbit/s)...
Hash of data verified.
Compressed 504176 bytes to 288842...
Writing at 0x00010000... (11 %)
Writing at 0x00016c9a... (22 %)
...
Writing at 0x0007a45b... (100 %)
Wrote 504176 bytes (288842 compressed) at 0x00010000 in 6.8 seconds (effective 594.2 kbit/s)...
Hash of data verified.

Leaving...
Hard resetting via RTS pin...
========================== [SUCCESS] Took 8.94 seconds ==========================
```

#### 2. 상세 업로드 로그
```bash
~/.platformio/penv/bin/pio run --target upload --verbose
```

### 📺 실시간 시리얼 모니터링

#### 1. 기본 시리얼 모니터
```bash
~/.platformio/penv/bin/pio device monitor
```

**실시간 출력 예시:**
```
--- Terminal on /dev/ttyUSB0 - 115200,8,N,1 ---
M5Stack Core3 + LLM Module
Initializing...
Checking LLM Module...
LLM Module connected!
Resetting LLM Module...
Setting up LLM...
LLM ready! Work ID: llm.1001
=== LLM Assistant Ready ===

Q1: What is 1 + 1 equal to?
A: The answer to 1 + 1 is 2. This is a basic addition problem in arithmetic.
---
Q2: Tell me a fun fact about the number 2
A: Here's a fun fact about the number 2: It's the only even prime number! All other even numbers can be divided by 2, making them composite numbers, but 2 itself is only divisible by 1 and 2, which makes it prime.
---
```

#### 2. 타임스탬프가 포함된 모니터링
```bash
~/.platformio/penv/bin/pio device monitor --filter time
```

**출력 예시:**
```
--- Terminal on /dev/ttyUSB0 - 115200,8,N,1 ---
2025-10-12 03:04:15.123 > M5Stack Core3 + LLM Module
2025-10-12 03:04:15.124 > Initializing...
2025-10-12 03:04:16.250 > Checking LLM Module...
2025-10-12 03:04:17.890 > LLM Module connected!
2025-10-12 03:04:18.123 > Resetting LLM Module...
2025-10-12 03:04:20.456 > Setting up LLM...
2025-10-12 03:04:22.789 > LLM ready! Work ID: llm.1001
```

#### 3. 로그 파일 자동 저장
```bash
~/.platformio/penv/bin/pio device monitor --filter time --filter log2file
```

이 명령은 모든 출력을 화면에 보여줌과 동시에 `logs/` 폴더에 자동으로 저장합니다.

**로그 파일 위치:**
```
/home/siusiu/PlatformIO1/logs/
├── 2025-10-12_03-04-15.log
├── 2025-10-12_03-05-23.log
└── ...
```

#### 4. 고급 필터링 옵션

**ESP32 디버그 로그 레벨 필터링:**
```bash
# 에러만 표시
~/.platformio/penv/bin/pio device monitor --filter esp32_exception_decoder

# 특정 문자열 필터링
~/.platformio/penv/bin/pio device monitor --filter "colorize" --filter "time"
```

**Hexadecimal 디버그:**
```bash
~/.platformio/penv/bin/pio device monitor --encoding hexlify
```

### 🔧 실시간 디버깅 환경

#### 1. 한 번에 빌드, 업로드, 모니터
```bash
# 빌드 -> 업로드 -> 모니터링을 연속으로
~/.platformio/penv/bin/pio run --target upload && ~/.platformio/penv/bin/pio device monitor --filter time
```

#### 2. 자동 재시작 모니터링
platformio.ini에 다음 설정을 추가하면 자동으로 모니터링이 시작됩니다:

```ini
[env:m5stack-cores3]
platform = espressif32
board = m5stack-cores3
framework = arduino
; ... 기존 설정 ...

; 모니터링 설정
monitor_speed = 115200
monitor_filters = time, log2file
monitor_port = /dev/ttyUSB0  ; 필요시 포트 고정
```

#### 3. 실시간 성능 모니터링

**메모리 사용량 확인:**
```cpp
// main.cpp에 추가할 디버그 코드
void printMemoryUsage() {
    Serial.printf("Free heap: %d bytes\n", ESP.getFreeHeap());
    Serial.printf("Free PSRAM: %d bytes\n", ESP.getFreePsram());
    Serial.printf("CPU freq: %d MHz\n", ESP.getCpuFreqMHz());
}

void loop() {
    // 기존 코드...
    
    // 5초마다 메모리 상태 출력
    static unsigned long lastPrint = 0;
    if (millis() - lastPrint > 5000) {
        printMemoryUsage();
        lastPrint = millis();
    }
}
```

#### 4. LLM Module 통신 디버깅

**UART 통신 로그 확인:**
```cpp
// 디버그용 코드 예시 (main.cpp에 추가)
void debugLLMComm(const String& direction, const String& message) {
    Serial.printf("[LLM %s] %s\n", direction.c_str(), message.c_str());
}

// LLM 통신 시 호출
void setup() {
    // ... 기존 초기화 코드 ...
    
    Serial.println("=== LLM Communication Debug ===");
    debugLLMComm("SEND", "Checking connection...");
    
    if (module_llm.checkConnection()) {
        debugLLMComm("RECV", "Connection OK");
    }
}
```

### 🚨 일반적인 로그 분석 방법

#### 1. 연결 문제 디버깅
**LLM Module 연결 실패 시 나타나는 로그:**
```
Checking LLM Module...
Checking LLM Module...  // 반복되면 연결 실패
```

**해결 방법:**
- Port C 연결 확인
- LLM Module 전원 상태 확인 (LED 색상)
- UART 핀 연결 확인 (RX↔TX 교차)

#### 2. 메모리 부족 문제
**메모리 부족 시 나타나는 로그:**
```
E (12345) esp_heap_caps: heap_caps_alloc failed
Guru Meditation Error: Core 1 panic'ed (LoadProhibited)
```

**해결 방법:**
- 큰 배열이나 객체를 PSRAM으로 이동
- 메모리 누수 확인
- 코드 최적화

#### 3. 네트워크 관련 문제 (향후 확장 시)
```
WiFi connection failed
E (45678) wifi: wifi disconnect reason 201
```

### 📋 실시간 로그 체크리스트

**개발 시 권장 워크플로:**

1. **빌드 단계**
   ```bash
   ~/.platformio/penv/bin/pio run --verbose
   ```
   - 컴파일 에러 확인
   - 라이브러리 의존성 확인
   - 메모리 사용량 확인

2. **업로드 단계**
   ```bash
   ~/.platformio/penv/bin/pio run --target upload --verbose
   ```
   - 포트 자동 감지 확인
   - 플래시 메모리 쓰기 진행률
   - 업로드 성공/실패 확인

3. **실행 단계**
   ```bash
   ~/.platformio/penv/bin/pio device monitor --filter time --filter log2file
   ```
   - 초기화 과정 모니터링
   - LLM Module 연결 상태
   - 실시간 응답 확인
   - 에러 메시지 추적

4. **장기 테스트**
   ```bash
   # 백그라운드에서 로그 저장
   nohup ~/.platformio/penv/bin/pio device monitor --filter time --filter log2file > output.log 2>&1 &
   ```

이러한 실시간 모니터링 기능을 통해 개발 과정에서 문제를 즉시 발견하고 해결할 수 있습니다.

## 샘플 프로그램 설명

`src/main.cpp`에는 LLM Module을 사용한 텍스트 어시스턴트 예제가 포함되어 있습니다:

### 주요 기능

1. **초기화**
   - M5Stack Core3 초기화
   - Port C를 통한 LLM Module 연결 (UART)
   - LLM Module 연결 확인 및 리셋
   - LLM 작업 ID 생성

2. **질문-응답 루프**
   - 자동으로 다양한 질문 생성 (수학, 일반 지식)
   - LLM Module에 질문 전송
   - 추론 결과를 화면에 표시

### 사용 가능한 예제들

M5Module-LLM 라이브러리는 다음과 같은 예제를 제공합니다:

- **TextAssistant**: 텍스트 기반 질의응답
- **SerialTextAssistant**: 시리얼 입력을 받는 대화형 어시스턴트
- **VoiceAssistant**: KWS + ASR + LLM + TTS를 활용한 음성 어시스턴트
- **KWS_ASR**: 웨이크워드 감지 및 음성 인식
- **TTS**: 텍스트를 음성으로 변환

## 문제 해결

### USB 장치가 인식되지 않을 때

```bash
# USB 장치 확인
lsusb

# 커널 메시지 확인
dmesg | tail -n 20

# 사용자를 dialout 그룹에 추가 (로그아웃 후 재로그인 필요)
sudo usermod -a -G dialout $USER
```

### 빌드 에러 발생 시

```bash
# 빌드 캐시 정리
~/.platformio/penv/bin/pio run --target clean

# 라이브러리 재설치
rm -rf .pio/libdeps
~/.platformio/penv/bin/pio run
```

### LLM Module 연결 문제

1. LLM Module이 Core3의 Port C에 올바르게 연결되었는지 확인
2. LLM Module의 전원이 켜져 있는지 확인 (LED 상태 확인)
   - 빨간색: 초기화 중
   - 초록색: 초기화 완료
3. UART 연결 핀 확인 (RX↔TX 교차 연결)

## 참고 자료

### 공식 문서
- [M5Stack CoreS3 문서](https://docs.m5stack.com/en/core/CoreS3)
- [Module LLM 문서](https://docs.m5stack.com/en/module/Module-llm)
- [Module LLM Arduino 가이드](https://docs.m5stack.com/en/guide/llm/llm/arduino)
- [PlatformIO M5Stack CoreS3](https://docs.platformio.org/en/latest/boards/espressif32/m5stack-cores3.html)

### GitHub 저장소
- [M5CoreS3 Library](https://github.com/m5stack/M5CoreS3)
- [M5Module-LLM Library](https://github.com/m5stack/M5Module-LLM)
- [M5Unified Library](https://github.com/m5stack/M5Unified)
- [StackFlow Framework](https://github.com/m5stack/StackFlow)

### LLM Module API
- [JSON API 문서](https://github.com/m5stack/StackFlow/tree/main/doc)
- [UiFlow2 API](https://uiflow-micropython.readthedocs.io/en/latest/module/llm.html)
- [OpenAI API 튜토리얼](https://docs.m5stack.com/en/stackflow/openai_api/intro)

## 라이선스

이 프로젝트는 M5Stack의 예제를 기반으로 하며, MIT 라이선스를 따릅니다.
