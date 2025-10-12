# 배포 및 빌드 가이드 (Deployment & Build Guide)

## 개요

본 문서는 M5Stack Core3 + LLM Module 프로젝트의 빌드, 배포, 그리고 프로덕션 환경 관리 방법을 다룹니다.

## 1. 빌드 시스템 구성

### 1.1 빌드 환경 설정

#### 개발 환경 빌드
```bash
# 개발용 빌드 (디버그 정보 포함)
~/.platformio/penv/bin/pio run --environment m5stack-cores3-debug

# 릴리즈 빌드 (최적화 포함)
~/.platformio/penv/bin/pio run --environment m5stack-cores3-release
```

#### platformio.ini 환경 설정
```ini
; 개발 환경
[env:m5stack-cores3-debug]
platform = espressif32
board = m5stack-cores3
framework = arduino
build_type = debug
build_flags = 
    -DDEBUG=1
    -DCORE_DEBUG_LEVEL=5
    -O0
    -g3
monitor_filters = 
    esp32_exception_decoder
    time
    log2file

; 릴리즈 환경
[env:m5stack-cores3-release]
platform = espressif32
board = m5stack-cores3
framework = arduino
build_type = release
build_flags = 
    -DNDEBUG
    -Os
    -ffunction-sections
    -fdata-sections
build_unflags = -Os
monitor_filters = time

; 프로덕션 환경
[env:m5stack-cores3-production]
extends = env:m5stack-cores3-release
build_flags = 
    ${env:m5stack-cores3-release.build_flags}
    -DPRODUCTION=1
    -DENABLE_OTA=1
```

### 1.2 자동화된 빌드 스크립트

#### build-all.sh
```bash
#!/bin/bash
# 전체 환경 빌드 스크립트

PIO="$HOME/.platformio/penv/bin/pio"
BUILD_DIR="./builds"
DATE=$(date +%Y%m%d_%H%M%S)

echo "=========================================="
echo "M5Stack Core3 + LLM Module 빌드 시스템"
echo "빌드 시간: $DATE"
echo "=========================================="

# 빌드 디렉토리 생성
mkdir -p $BUILD_DIR

# 환경별 빌드
environments=("m5stack-cores3-debug" "m5stack-cores3-release" "m5stack-cores3-production")

for env in "${environments[@]}"; do
    echo "빌드 중: $env"
    
    $PIO run --environment $env --verbose
    
    if [ $? -eq 0 ]; then
        # 성공적인 빌드 파일 복사
        cp .pio/build/$env/firmware.bin $BUILD_DIR/${env}_${DATE}.bin
        cp .pio/build/$env/firmware.elf $BUILD_DIR/${env}_${DATE}.elf
        
        # 파일 크기 및 해시 정보 생성
        ls -lh $BUILD_DIR/${env}_${DATE}.bin
        sha256sum $BUILD_DIR/${env}_${DATE}.bin > $BUILD_DIR/${env}_${DATE}.sha256
        
        echo "✓ $env 빌드 완료"
    else
        echo "✗ $env 빌드 실패"
        exit 1
    fi
    
    echo "---"
done

echo "모든 빌드 완료. 파일 위치: $BUILD_DIR"
```

## 2. 펌웨어 배포 전략

### 2.1 단일 장치 배포

#### USB 케이블을 통한 직접 배포
```bash
# 기본 업로드
~/.platformio/penv/bin/pio run --target upload --environment m5stack-cores3-production

# 특정 포트 지정
~/.platformio/penv/bin/pio run --target upload --upload-port /dev/ttyUSB0

# 업로드 속도 조정
~/.platformio/penv/bin/pio run --target upload --upload-speed 921600
```

#### esptool을 이용한 수동 배포
```bash
# esptool 직접 사용
esptool.py --chip esp32s3 --port /dev/ttyUSB0 --baud 460800 \
  write_flash -z \
  0x0000 bootloader.bin \
  0x8000 partitions.bin \
  0xe000 boot_app0.bin \
  0x10000 firmware.bin

# 플래시 지우기 (필요시)
esptool.py --chip esp32s3 --port /dev/ttyUSB0 erase_flash
```

### 2.2 대량 배포 시스템

#### 배치 배포 스크립트
```bash
#!/bin/bash
# mass-deploy.sh - 대량 배포 스크립트

FIRMWARE_FILE="./builds/m5stack-cores3-production_latest.bin"
LOG_FILE="./deployment_log_$(date +%Y%m%d_%H%M%S).log"

echo "대량 배포 시작: $(date)" | tee $LOG_FILE

# 연결된 모든 ESP32 장치 감지
devices=$(~/.platformio/penv/bin/pio device list | grep "/dev/tty" | awk '{print $1}')

if [ -z "$devices" ]; then
    echo "연결된 장치가 없습니다." | tee -a $LOG_FILE
    exit 1
fi

echo "감지된 장치:" | tee -a $LOG_FILE
echo "$devices" | tee -a $LOG_FILE

# 각 장치에 배포
success_count=0
total_count=0

for device in $devices; do
    total_count=$((total_count + 1))
    echo "장치 $device 배포 중..." | tee -a $LOG_FILE
    
    # 배포 실행
    ~/.platformio/penv/bin/pio run --target upload --upload-port $device --environment m5stack-cores3-production
    
    if [ $? -eq 0 ]; then
        echo "✓ $device 배포 성공" | tee -a $LOG_FILE
        success_count=$((success_count + 1))
    else
        echo "✗ $device 배포 실패" | tee -a $LOG_FILE
    fi
    
    echo "---" | tee -a $LOG_FILE
done

echo "배포 완료: $success_count/$total_count 성공" | tee -a $LOG_FILE
```

### 2.3 OTA (Over-The-Air) 업데이트

#### OTA 기능 구현
```cpp
#include <ArduinoOTA.h>
#include <WiFi.h>

class OTAManager {
private:
    bool otaEnabled = false;
    String currentVersion = "1.0.0";
    
public:
    void setup() {
        #ifdef ENABLE_OTA
        if (WiFi.status() == WL_CONNECTED) {
            ArduinoOTA.setHostname("m5cores3-llm");
            ArduinoOTA.setPassword("secure_password");
            
            ArduinoOTA.onStart([this]() {
                M5.Display.clear();
                M5.Display.println("OTA 업데이트 시작...");
            });
            
            ArduinoOTA.onEnd([this]() {
                M5.Display.println("OTA 업데이트 완료!");
            });
            
            ArduinoOTA.onProgress([this](unsigned int progress, unsigned int total) {
                int percent = (progress / (total / 100));
                M5.Display.printf("진행률: %u%%\r", percent);
            });
            
            ArduinoOTA.onError([this](ota_error_t error) {
                M5.Display.printf("OTA 오류[%u]: ", error);
                if (error == OTA_AUTH_ERROR) M5.Display.println("인증 실패");
                else if (error == OTA_BEGIN_ERROR) M5.Display.println("시작 실패");
                else if (error == OTA_CONNECT_ERROR) M5.Display.println("연결 실패");
                else if (error == OTA_RECEIVE_ERROR) M5.Display.println("수신 실패");
                else if (error == OTA_END_ERROR) M5.Display.println("종료 실패");
            });
            
            ArduinoOTA.begin();
            otaEnabled = true;
        }
        #endif
    }
    
    void handle() {
        if (otaEnabled) {
            ArduinoOTA.handle();
        }
    }
    
    String getVersion() { return currentVersion; }
};

OTAManager otaManager;

void setup() {
    M5.begin();
    
    // WiFi 연결
    WiFi.begin("your_ssid", "your_password");
    while (WiFi.status() != WL_CONNECTED) {
        delay(1000);
    }
    
    otaManager.setup();
}

void loop() {
    otaManager.handle();
    // 기타 메인 로직
}
```

## 3. 버전 관리 및 릴리즈

### 3.1 의미론적 버전 관리

#### 버전 명명 규칙
```
MAJOR.MINOR.PATCH-PRERELEASE+BUILD

예시:
1.0.0          - 첫 번째 안정 릴리즈
1.1.0          - 새 기능 추가
1.1.1          - 버그 수정
2.0.0          - 호환성 깨지는 변경
1.2.0-beta.1   - 베타 릴리즈
1.2.0+20231012 - 빌드 메타데이터
```

#### 버전 정보 자동화
```cpp
// version.h (자동 생성)
#ifndef VERSION_H
#define VERSION_H

#define VERSION_MAJOR 1
#define VERSION_MINOR 2
#define VERSION_PATCH 0
#define VERSION_STRING "1.2.0"
#define BUILD_DATE __DATE__
#define BUILD_TIME __TIME__
#define GIT_COMMIT "a1b2c3d4"

#endif
```

#### 버전 생성 스크립트
```bash
#!/bin/bash
# generate-version.sh

VERSION_FILE="include/version.h"
GIT_COMMIT=$(git rev-parse --short HEAD)
BUILD_DATE=$(date +%Y%m%d)
BUILD_TIME=$(date +%H%M%S)

# 버전 파일 생성
cat > $VERSION_FILE << EOF
#ifndef VERSION_H
#define VERSION_H

#define VERSION_MAJOR 1
#define VERSION_MINOR 2  
#define VERSION_PATCH 0
#define VERSION_STRING "1.2.0"
#define BUILD_DATE "$BUILD_DATE"
#define BUILD_TIME "$BUILD_TIME"
#define GIT_COMMIT "$GIT_COMMIT"

#endif
EOF

echo "버전 파일 생성됨: $VERSION_FILE"
```

### 3.2 CI/CD 파이프라인

#### GitHub Actions 워크플로우
```yaml
# .github/workflows/build-and-deploy.yml
name: Build and Deploy

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]
  release:
    types: [ published ]

jobs:
  build:
    runs-on: ubuntu-latest
    
    steps:
    - name: Checkout code
      uses: actions/checkout@v3
      
    - name: Setup Python
      uses: actions/setup-python@v4
      with:
        python-version: '3.9'
        
    - name: Install PlatformIO
      run: |
        python -m pip install --upgrade pip
        pip install platformio
        
    - name: Generate version info
      run: |
        chmod +x scripts/generate-version.sh
        ./scripts/generate-version.sh
        
    - name: Build firmware
      run: |
        pio run --environment m5stack-cores3-production
        
    - name: Create build artifacts
      run: |
        mkdir -p artifacts
        cp .pio/build/m5stack-cores3-production/firmware.bin artifacts/
        cp .pio/build/m5stack-cores3-production/firmware.elf artifacts/
        
    - name: Upload artifacts
      uses: actions/upload-artifact@v3
      with:
        name: firmware-${{ github.sha }}
        path: artifacts/
        
  deploy:
    needs: build
    runs-on: ubuntu-latest
    if: github.event_name == 'release'
    
    steps:
    - name: Download artifacts
      uses: actions/download-artifact@v3
      
    - name: Deploy to production
      run: |
        # 프로덕션 배포 로직
        echo "프로덕션 배포 실행"
```

## 4. 품질 보증 및 테스팅

### 4.1 빌드 검증

#### 빌드 후 자동 검증
```bash
#!/bin/bash
# verify-build.sh

FIRMWARE_FILE=".pio/build/m5stack-cores3-production/firmware.bin"

echo "빌드 검증 시작..."

# 파일 존재 확인
if [ ! -f "$FIRMWARE_FILE" ]; then
    echo "✗ 펌웨어 파일이 없습니다: $FIRMWARE_FILE"
    exit 1
fi

# 파일 크기 검증
FILE_SIZE=$(stat -c%s "$FIRMWARE_FILE")
MIN_SIZE=500000  # 500KB
MAX_SIZE=4000000 # 4MB

if [ $FILE_SIZE -lt $MIN_SIZE ]; then
    echo "✗ 펌웨어 크기가 너무 작습니다: $FILE_SIZE bytes"
    exit 1
elif [ $FILE_SIZE -gt $MAX_SIZE ]; then
    echo "✗ 펌웨어 크기가 너무 큽니다: $FILE_SIZE bytes"
    exit 1
fi

echo "✓ 펌웨어 크기 적절: $FILE_SIZE bytes"

# ELF 파일 분석
ELF_FILE=".pio/build/m5stack-cores3-production/firmware.elf"
if [ -f "$ELF_FILE" ]; then
    echo "메모리 사용량 분석:"
    ~/.platformio/penv/bin/pio run --target size --environment m5stack-cores3-production
fi

echo "빌드 검증 완료"
```

### 4.2 하드웨어 테스트

#### 자동화된 하드웨어 테스트
```cpp
// hardware_test.cpp
class HardwareTest {
public:
    bool runAllTests() {
        bool allPassed = true;
        
        allPassed &= testDisplay();
        allPassed &= testAudio();
        allPassed &= testSensors();
        allPassed &= testLLMConnection();
        
        return allPassed;
    }
    
private:
    bool testDisplay() {
        M5.Display.clear();
        M5.Display.fillScreen(TFT_RED);
        delay(500);
        M5.Display.fillScreen(TFT_GREEN);
        delay(500);
        M5.Display.fillScreen(TFT_BLUE);
        delay(500);
        M5.Display.clear();
        
        Serial.println("✓ 디스플레이 테스트 통과");
        return true;
    }
    
    bool testAudio() {
        M5.Speaker.begin();
        M5.Speaker.tone(1000, 200);  // 1kHz, 200ms
        delay(300);
        
        M5.Mic.begin();
        size_t bytes_read;
        int16_t buffer[128];
        bool micWorking = M5.Mic.read(buffer, 128, &bytes_read);
        
        if (micWorking && bytes_read > 0) {
            Serial.println("✓ 오디오 테스트 통과");
            return true;
        } else {
            Serial.println("✗ 마이크 테스트 실패");
            return false;
        }
    }
    
    bool testSensors() {
        auto imu = M5.Imu.getImuData();
        
        if (abs(imu.accel.x) < 20 && abs(imu.accel.y) < 20 && abs(imu.accel.z) < 20) {
            Serial.println("✓ IMU 테스트 통과");
            return true;
        } else {
            Serial.println("✗ IMU 테스트 실패");
            return false;
        }
    }
    
    bool testLLMConnection() {
        if (module_llm.checkConnection()) {
            Serial.println("✓ LLM Module 연결 테스트 통과");
            return true;
        } else {
            Serial.println("✗ LLM Module 연결 실패");
            return false;
        }
    }
};
```

## 5. 프로덕션 환경 관리

### 5.1 설정 관리

#### 환경별 설정 파일
```cpp
// config.h
#ifndef CONFIG_H
#define CONFIG_H

#ifdef PRODUCTION
    #define LOG_LEVEL 2                    // ERROR만 로그
    #define ENABLE_DEBUG_OUTPUT false
    #define WATCHDOG_TIMEOUT 30000        // 30초
    #define WIFI_TIMEOUT 10000            // 10초
#elif DEBUG
    #define LOG_LEVEL 5                    // 모든 로그
    #define ENABLE_DEBUG_OUTPUT true
    #define WATCHDOG_TIMEOUT 0            // 비활성화
    #define WIFI_TIMEOUT 30000            // 30초
#endif

// 공통 설정
#define DEVICE_NAME "M5Core3-LLM"
#define VERSION VERSION_STRING
#define UART_BAUD_RATE 115200

#endif
```

### 5.2 모니터링 및 로깅

#### 프로덕션 로깅 시스템
```cpp
class ProductionLogger {
private:
    enum LogLevel { ERROR=1, WARN=2, INFO=3, DEBUG=4, VERBOSE=5 };
    
public:
    void log(LogLevel level, const String& message) {
        if (level <= LOG_LEVEL) {
            String timestamp = getCurrentTimestamp();
            String levelStr = getLevelString(level);
            
            String logEntry = timestamp + " [" + levelStr + "] " + message;
            
            Serial.println(logEntry);
            
            // 프로덕션에서는 파일에도 저장
            #ifdef PRODUCTION
            saveToFile(logEntry);
            #endif
        }
    }
    
    void error(const String& message) { log(ERROR, message); }
    void warn(const String& message) { log(WARN, message); }
    void info(const String& message) { log(INFO, message); }
    
private:
    void saveToFile(const String& logEntry) {
        // SD 카드나 SPIFFS에 로그 저장
    }
};

ProductionLogger logger;
```

---

**문서 버전**: 1.0  
**최종 수정**: 2025-10-12  
**작성자**: 개발팀
