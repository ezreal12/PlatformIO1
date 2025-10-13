# 문제 해결 및 자주 묻는 질문 (Troubleshooting & FAQ)

## 개요

본 문서는 M5Stack Core3 + LLM Module 프로젝트의 일반적인 문제 해결 방법과 자주 묻는 질문에 대한 답변을 제공합니다.

## 1. 하드웨어 문제 해결

### 1.1 전원 및 부팅 문제

#### Core3가 부팅되지 않습니다
**증상**: 전원 버튼을 눌러도 화면이 켜지지 않음
**가능한 원인 및 해결책**:
1. **배터리 방전**: USB-C 케이블을 연결하여 최소 10분간 충전 후 다시 시도
2. **전원 관리 IC 문제**: 전원 버튼을 10초 이상 길게 눌러 강제 리셋
3. **부트로더 손상**: 다음 명령어로 펌웨어 재설치
   ```bash
   ~/.platformio/penv/bin/pio run --target erase_flash
   ~/.platformio/penv/bin/pio run --target upload
   ```

#### LLM Module이 인식되지 않습니다
**증상**: Core3는 작동하나 LLM Module과 통신 안됨
**가능한 원인 및 해결책**:
1. **연결 문제**: 모듈이 올바르게 삽입되었는지 확인
2. **모듈 초기화 실패**: 재부팅 후 초기화 로그 확인
3. **펌웨어 호환성**: Core3와 LLM Module의 펌웨어 버전 호환성 확인
4. **UART 설정 오류**: 코드에서 UART 설정 확인 (115200 baud, 8N1)

### 1.2 디스플레이 문제

#### 화면이 깜빡이거나 표시가 잘못됩니다
**증상**: 화면 깜빡임, 색상 왜곡, 화면 깨짐
**가능한 원인 및 해결책**:
1. **메모리 부족**: PSRAM 활성화 확인
2. **그래픽 버퍼 문제**: 버퍼 크기 및 초기화 코드 확인
3. **드라이버 충돌**: M5Unified 최신 버전으로 업데이트
   ```cpp
   // platformio.ini에서 버전 지정
   lib_deps = m5stack/M5Unified@^0.1.6
   ```

#### 터치 기능이 작동하지 않습니다
**증상**: 터치 입력에 반응 없음
**가능한 원인 및 해결책**:
1. **터치 보정 필요**: 터치 캘리브레이션 실행
   ```cpp
   M5.Touch.calibrate();
   ```
2. **I2C 버스 충돌**: I2C 버스 스캔으로 주소 충돌 확인
3. **터치 드라이버 문제**: 터치 초기화 코드 확인
   ```cpp
   if (!M5.Touch.begin()) {
     Serial.println("터치 초기화 실패");
   }
   ```

### 1.3 오디오 문제

#### 마이크가 입력을 캡처하지 않습니다
**증상**: 음성 명령이 인식되지 않음
**가능한 원인 및 해결책**:
1. **볼륨 설정**: 마이크 게인 확인
   ```cpp
   M5.Mic.setInputMode(m5::mic_mode_t::mic_mode_input);
   M5.Mic.setInputGain(30); // 게인 증가
   ```
2. **마이크 초기화 실패**: 초기화 코드 확인
   ```cpp
   if (!M5.Mic.begin()) {
     Serial.println("마이크 초기화 실패");
   }
   ```
3. **코덱 설정 문제**: ES7210 코덱 설정 확인
4. **배선 문제**: Core3 내부 마이크 연결 상태 확인

#### 스피커에서 소리가 나지 않습니다
**증상**: TTS 출력 또는 비프음이 들리지 않음
**가능한 원인 및 해결책**:
1. **볼륨 설정**: 볼륨 레벨 확인
   ```cpp
   M5.Speaker.setVolume(128); // 0-255
   ```
2. **오디오 파이프라인**: 오디오 출력 채널 확인
3. **스피커 손상**: 다른 오디오 파일로 테스트
4. **앰프 초기화 실패**: AW88298 앰프 초기화 로그 확인

## 2. 소프트웨어 문제 해결

### 2.1 빌드 및 업로드 문제

#### 컴파일 에러가 발생합니다
**증상**: 빌드 시 컴파일 오류 발생
**가능한 원인 및 해결책**:
1. **라이브러리 버전 충돌**: 의존성 버전 확인
   ```ini
   # platformio.ini
   lib_deps =
       m5stack/M5Unified@^0.1.6
       m5stack/M5Module-LLM
   ```
2. **헤더 파일 누락**: 필요한 모든 헤더가 포함되었는지 확인
3. **ESP32-S3 지원**: 플랫폼 버전 확인
   ```ini
   platform = espressif32@^6.3.0
   board = m5stack-cores3
   ```
4. **메모리 설정**: PSRAM 설정 확인
   ```ini
   build_flags =
       -DBOARD_HAS_PSRAM
       -mfix-esp32-psram-cache-issue
   ```

#### 업로드가 실패합니다
**증상**: 펌웨어 업로드 시 오류 발생
**가능한 원인 및 해결책**:
1. **포트 권한 문제**: 포트 권한 확인 (Linux)
   ```bash
   sudo chmod 666 /dev/ttyUSB0
   # 또는 사용자를 dialout 그룹에 추가
   sudo usermod -a -G dialout $USER
   ```
2. **USB 드라이버 문제**: 드라이버 재설치
3. **부트로더 모드**: Core3를 부트로더 모드로 전환
   ```
   1. C 버튼(측면 전원 버튼) 누른 상태에서
   2. B 버튼(중간 버튼) 짧게 누르기
   3. C 버튼 계속 누른 상태에서
   4. B 버튼 다시 누르기
   ```
4. **플래싱 속도**: 업로드 속도 낮추기
   ```ini
   upload_speed = 115200
   ```

### 2.2 LLM Module 통신 문제

#### LLM Module과의 통신이 실패합니다
**증상**: UART 통신 오류 메시지
**가능한 원인 및 해결책**:
1. **시리얼 설정**: 통신 매개변수 확인
   ```cpp
   Serial2.begin(115200, SERIAL_8N1, 18, 17);
   ```
2. **명령어 형식**: JSON 형식 확인
   ```cpp
   // 올바른 형식
   String cmd = "{\"command\":\"llm.setup\",\"params\":{}}";
   ```
3. **타임아웃 설정**: 응답 대기 시간 늘리기
   ```cpp
   const unsigned long TIMEOUT = 10000; // 10초로 증가
   ```
4. **버퍼 오버플로우**: 수신 버퍼 크기 확인
   ```cpp
   #define RX_BUFFER_SIZE 2048
   ```

#### LLM 추론이 중단되거나 완료되지 않습니다
**증상**: 응답 없음 또는 불완전한 응답
**가능한 원인 및 해결책**:
1. **메모리 부족**: 프롬프트 크기 축소 시도
2. **모델 문제**: 다른 모델로 테스트
3. **응답 길이 제한**: 최대 토큰 설정 확인
   ```cpp
   jsonDoc["params"]["max_tokens"] = 512;
   ```
4. **발열 문제**: 온도 확인 및 냉각 필요 여부 검토
   ```cpp
   // 온도 확인 코드
   float temp = getTemperature();
   if (temp > 60.0) {
     Serial.println("온도가 너무 높음: " + String(temp));
     // 냉각 또는 성능 조절
   }
   ```

### 2.3 성능 문제

#### 응답이 매우 느립니다
**증상**: LLM 또는 ASR 응답 지연 과도함
**가능한 원인 및 해결책**:
1. **CPU 부하**: 백그라운드 작업 최소화
2. **메모리 부족**: 메모리 사용량 모니터링
   ```cpp
   Serial.printf("Free heap: %d bytes\n", esp_get_free_heap_size());
   Serial.printf("Free PSRAM: %d bytes\n", esp_get_free_internal_heap_size());
   ```
3. **모델 크기**: 더 작은 모델 사용 고려
4. **로깅 최소화**: 릴리즈 빌드에서 로깅 비활성화
   ```ini
   build_flags = 
       -DCORE_DEBUG_LEVEL=1
   ```

#### 배터리가 빨리 소진됩니다
**증상**: 예상보다 짧은 배터리 수명
**가능한 원인 및 해결책**:
1. **전력 관리 최적화**: 저전력 모드 활용
   ```cpp
   void enterLightSleep() {
     M5.Power.lightSleep(SLEEP_SEC(30), /* 웨이크업 조건 */);
   }
   ```
2. **Wi-Fi 사용**: 불필요한 경우 Wi-Fi 끄기
   ```cpp
   WiFi.disconnect(true);
   WiFi.mode(WIFI_OFF);
   ```
3. **디스플레이 밝기**: 밝기 수준 낮추기
   ```cpp
   M5.Display.setBrightness(50); // 0-255
   ```
4. **프로세서 속도**: CPU 클럭 속도 조절
   ```cpp
   setCpuFrequencyMhz(80); // 240MHz에서 낮추기
   ```

## 3. 자주 묻는 질문 (FAQ)

### 3.1 일반 질문

#### Q: M5Stack Core3와 LLM Module을 어떻게 물리적으로 연결하나요?
**A**: Core3 본체 하단의 확장 포트에 LLM Module을 직접 삽입하여 연결합니다. 단방향으로만 삽입 가능하며, 연결 핀이 손상되지 않도록 주의하세요.

#### Q: 여러 모델을 동시에 사용할 수 있나요?
**A**: LLM Module은 최대 3개의 모델을 동시에 메모리에 로드할 수 있습니다. 다만, 메모리 제약으로 인해 총 크기에 제한이 있으며, 일반적으로 0.5B 크기의 모델 3개 정도가 가능합니다.

#### Q: 지원하는 언어는 무엇인가요?
**A**: 현재 중국어, 영어, 일본어, 한국어를 기본 지원합니다. 특히 한국어 ASR과 TTS는 별도 최적화되어 있습니다.

### 3.2 개발 질문

#### Q: 자체 모델을 LLM Module에 로드할 수 있나요?
**A**: 네, 지원되는 모델 형식(.llm)으로 변환한 후 LLM Module의 모델 디렉토리에 복사하면 됩니다. 자세한 변환 방법은 다음과 같습니다:
```bash
# GGUF 모델 변환 예시
python3 convert_gguf_to_llm.py --input model.gguf --output model.llm
# 변환된 모델 복사
adb push model.llm /opt/models/
```

#### Q: Core3와 LLM Module 간 통신 속도를 높일 수 있나요?
**A**: UART 통신 속도를 기본 115200에서 최대 921600 baud까지 높일 수 있습니다. 다만 안정성 테스트 후 사용하세요:
```cpp
// 더 높은 통신 속도 설정
Serial2.begin(460800, SERIAL_8N1, 18, 17);
```

#### Q: 어떤 확장 하드웨어와 함께 사용할 수 있나요?
**A**: Core3에는 다음 포트를 통해 확장 모듈을 연결할 수 있습니다:
- Port A: GPIO 1, 2
- Port B: GPIO 8, 9
- Port C: GPIO 17, 18 (LLM Module 사용 중)
M5Stack 호환 모듈 중 포트 C를 사용하지 않는 모듈은 대부분 호환됩니다.

### 3.3 사용 문제

#### Q: 웨이크워드 인식이 잘 되지 않습니다
**A**: 다음 사항을 시도해 보세요:
1. 조용한 환경에서 테스트
2. 마이크에서 약 30cm 거리에서 발화
3. 웨이크워드 감도 설정 조정
   ```cpp
   JsonDocument doc;
   doc["command"] = "kws.set_sensitivity";
   doc["params"]["sensitivity"] = 0.6; // 0.0~1.0, 높을수록 민감
   ```
4. 다양한 톤과 속도로 웨이크워드 발화 훈련

#### Q: 디바이스에서 충돌/크래시가 발생합니다
**A**: 다음 단계로 문제 해결:
1. 시리얼 모니터로 예외 정보 수집
2. 워치독 타이머 활성화하여 자동 재시작
   ```cpp
   #include <esp_task_wdt.h>
   void setup() {
     esp_task_wdt_init(15, true); // 15초 타임아웃, 시스템 리셋 활성화
     esp_task_wdt_add(NULL);
   }
   void loop() {
     // 정상 동작 시 워치독 리셋
     esp_task_wdt_reset();
   }
   ```
3. 코어 덤프 활성화
   ```ini
   # platformio.ini
   build_flags =
       -DCORE_DEBUG_LEVEL=5
       -DENABLE_CORE_DUMP
   ```
4. 메모리 누수 확인
   ```cpp
   void checkMemory() {
     static int lastFree = 0;
     int currentFree = esp_get_free_heap_size();
     if (lastFree != 0 && currentFree < lastFree - 10000) {
       Serial.printf("메모리 누수 가능성: %d -> %d\n", lastFree, currentFree);
     }
     lastFree = currentFree;
   }
   ```

## 4. 일반적인 오류 메시지 해석

### 4.1 Core3 오류 메시지

| 오류 메시지 | 원인 | 해결 방법 |
|------------|------|----------|
| `E (1234) psram: PSRAM ID read error 0xffffffff` | PSRAM 초기화 실패 | 빌드 플래그에 PSRAM 활성화 추가, 하드웨어 검사 |
| `Guru Meditation Error: Core 0 panic'ed (LoadProhibited)` | 잘못된 메모리 접근 | 포인터 null 체크, 배열 범위 검사, 스택 사용량 확인 |
| `E (4321) gpio: gpio_set_level: GPIO output gpio_num error` | 잘못된 GPIO 설정 | GPIO 번호 확인, 출력/입력 모드 설정 확인 |
| `Failed to initialize I2C bus` | I2C 통신 실패 | 연결 상태 확인, I2C 주소 스캔, 풀업 저항 확인 |

### 4.2 LLM Module 오류 메시지

| 오류 메시지 | 원인 | 해결 방법 |
|------------|------|----------|
| `{"error":"model not found"}` | 지정된 모델 없음 | 모델 이름 확인, 모델 디렉토리 확인 |
| `{"error":"inference timeout"}` | 추론 시간 초과 | 프롬프트 길이 축소, 모델 크기 확인, 온도 확인 |
| `{"error":"out of memory"}` | 메모리 부족 | 더 작은 모델 사용, 다른 작업 종료 |
| `{"error":"invalid json format"}` | 잘못된 명령 형식 | JSON 명령 형식 확인 |

## 5. 시스템 로그 분석

### 5.1 중요 로그 메시지

다음 로그 패턴을 모니터링하여 시스템 상태를 파악할 수 있습니다:

**정상 부팅 시퀀스**:
```
I (321) boot: ESP-IDF v5.1.2-dirty 2nd stage bootloader
I (325) boot: compile time Jun 20 2024 15:30:45
I (325) boot: chip revision: v0.1
I (329) boot.esp32s3: Boot SPI Speed : 80MHz
I (334) boot.esp32s3: SPI Mode       : DIO
I (339) boot: Loading partition table from flash...
I (1880) M5Unified: M5.Display: 320x240 IPS (portrait)
I (1890) M5Unified: M5.Speaker: Speaker enabled
I (1895) M5Unified: M5.Touch: FocalTech FT6336 (Capacitive)
I (1930) M5.LLM: LLM module connected on Serial2
I (2320) M5.LLM: LLM module initialized successfully
```

**오류 발생 패턴**:
```
E (1243) UART: UART read timeout
E (3456) M5.LLM: No response from LLM module
E (3470) M5.LLM: Connection failed, retrying...
```

### 5.2 로그 수집 방법

**시리얼 모니터 로그 저장**:
```bash
# Linux/macOS
pio device monitor --port /dev/ttyUSB0 --baud 115200 --filter time > system_log.txt

# Windows
pio device monitor --port COM3 --baud 115200 --filter time > system_log.txt
```

**코어 덤프 수집 및 분석**:
```bash
# 코어 덤프 수집
~/.platformio/penv/bin/esptool.py --chip esp32s3 --port /dev/ttyUSB0 --baud 115200 read_flash 0x110000 0x10000 core_dump.bin

# 코어 덤프 분석
~/.platformio/penv/bin/espcoredump.py info_corefile --core core_dump.bin --target esp32s3 --core-format raw ./build/firmware.elf
```

## 6. 고급 디버깅 및 진단

### 6.1 성능 프로파일링

**CPU 및 메모리 사용량 모니터링**:
```cpp
void performanceMonitor() {
  static unsigned long lastCheck = 0;
  if (millis() - lastCheck > 30000) {  // 30초마다
    lastCheck = millis();
    
    // 메모리 사용량
    Serial.printf("Free heap: %d bytes\n", esp_get_free_heap_size());
    Serial.printf("Min free heap: %d bytes\n", esp_get_minimum_free_heap_size());
    Serial.printf("Free PSRAM: %d bytes\n", esp_get_free_internal_heap_size());
    
    // CPU 사용량 (대략적인 측정)
    unsigned long startMicros = micros();
    unsigned long idleMicros = 0;
    for (int i = 0; i < 100; i++) {
      idleMicros += micros() - startMicros;
      yield();
    }
    int cpuUsage = 100 - (idleMicros / (micros() - startMicros) * 100);
    Serial.printf("Estimated CPU usage: %d%%\n", cpuUsage);
    
    // 태스크 정보 (FreeRTOS)
    char buf[400];
    vTaskGetRunTimeStats(buf);
    Serial.println("Task stats:");
    Serial.println(buf);
  }
}
```

### 6.2 진단 테스트 루틴

**하드웨어 자가 진단**:
```cpp
void runDiagnostics() {
  M5.Display.clear();
  M5.Display.setTextSize(2);
  
  // 디스플레이 테스트
  M5.Display.println("Display Test");
  testDisplay();
  
  // 버튼 테스트
  M5.Display.println("Button Test");
  testButtons();
  
  // 오디오 테스트
  M5.Display.println("Audio Test");
  testAudio();
  
  // 센서 테스트
  M5.Display.println("Sensor Test");
  testSensors();
  
  // LLM Module 테스트
  M5.Display.println("LLM Test");
  testLLMModule();
  
  M5.Display.println("Diagnostics Complete");
}

bool testLLMModule() {
  // LLM Module 통신 테스트
  bool success = false;
  String cmd = "{\"command\":\"sys.status\",\"params\":{}}";
  Serial2.println(cmd);
  
  unsigned long startTime = millis();
  while (millis() - startTime < 5000) {
    if (Serial2.available()) {
      String response = Serial2.readStringUntil('\n');
      if (response.indexOf("status") != -1) {
        success = true;
        break;
      }
    }
    delay(10);
  }
  
  return success;
}
```

## 부록: 유용한 스크립트 및 도구

### 시스템 모니터링 스크립트

**monitor.py**: 시스템 상태 모니터링 및 시각화
```python
import serial
import time
import matplotlib.pyplot as plt
from datetime import datetime
import json

# 시리얼 포트 설정
ser = serial.Serial('/dev/ttyUSB0', 115200)
memory_history = []
cpu_history = []
temperature_history = []
time_history = []

plt.figure(figsize=(12, 8))
plt.ion()

while True:
    try:
        # 주기적인 상태 요청
        ser.write(b'{"command":"status"}\n')
        
        # 응답 읽기
        line = ser.readline().decode('utf-8').strip()
        if line.startswith('{') and line.endswith('}'):
            data = json.loads(line)
            if 'status' in data:
                now = datetime.now().strftime('%H:%M:%S')
                time_history.append(now)
                memory_history.append(data['status']['free_memory'] / 1024)
                cpu_history.append(data['status']['cpu_usage'])
                temperature_history.append(data['status']['temperature'])
                
                # 최근 30개 데이터만 표시
                if len(time_history) > 30:
                    time_history.pop(0)
                    memory_history.pop(0)
                    cpu_history.pop(0)
                    temperature_history.pop(0)
                
                # 그래프 업데이트
                plt.clf()
                plt.subplot(3, 1, 1)
                plt.title('System Monitoring')
                plt.plot(time_history, memory_history, 'b-')
                plt.ylabel('Free Memory (KB)')
                
                plt.subplot(3, 1, 2)
                plt.plot(time_history, cpu_usage_history, 'r-')
                plt.ylabel('CPU Usage (%)')
                
                plt.subplot(3, 1, 3)
                plt.plot(time_history, temperature_history, 'g-')
                plt.ylabel('Temperature (°C)')
                plt.xlabel('Time')
                
                plt.tight_layout()
                plt.pause(0.1)
        
        time.sleep(1)
    except KeyboardInterrupt:
        break
    except Exception as e:
        print(f"Error: {e}")
        time.sleep(1)

ser.close()
plt.ioff()
plt.show()
```

---

**문서 버전**: 1.0
**최종 수정**: 2025-10-12
**작성자**: 기술지원팀
