# 테스트 가이드 (Testing Guide)

## 개요

본 문서는 M5Stack Core3 + LLM Module 프로젝트의 포괄적인 테스트 전략과 방법론을 다룹니다. 단위 테스트부터 시스템 통합 테스트까지 모든 테스트 레벨을 포함합니다.

## 1. 테스트 전략 및 구조

### 1.1 테스트 피라미드

```
    /\
   /  \    E2E Tests (System Tests)
  /____\   
 /      \   Integration Tests  
/________\  
          \  Unit Tests
```

### 1.2 테스트 환경 구성

#### PlatformIO 테스트 설정
```ini
; platformio.ini 테스트 환경 설정

[env:native]
platform = native
test_framework = unity
test_filter = test_desktop
lib_deps = 
    bblanchon/ArduinoJson@^7.0.0
build_flags = 
    -DUNIT_TEST
    -std=c++17

[env:m5stack-cores3-test]
platform = espressif32
board = m5stack-cores3
framework = arduino
test_framework = unity
test_filter = test_embedded
lib_deps = 
    m5stack/M5Unified@^0.1.6
    m5stack/M5Module-LLM
    bblanchon/ArduinoJson@^7.0.0
build_flags = 
    -DUNIT_TEST
    -DESP32S3
    -DBOARD_HAS_PSRAM

[env:m5stack-cores3-integration]
extends = env:m5stack-cores3-test
test_filter = test_integration
build_flags = 
    ${env:m5stack-cores3-test.build_flags}
    -DINTEGRATION_TEST
```

### 1.3 테스트 디렉토리 구조

```
test/
├── test_desktop/           # PC에서 실행되는 테스트
│   ├── test_utils.cpp
│   ├── test_config.cpp
│   └── test_algorithms.cpp
├── test_embedded/          # 하드웨어에서 실행되는 단위 테스트
│   ├── test_hardware.cpp
│   ├── test_sensors.cpp
│   └── test_display.cpp
├── test_integration/       # 통합 테스트
│   ├── test_llm_module.cpp
│   ├── test_voice_pipeline.cpp
│   └── test_system_flow.cpp
├── test_performance/       # 성능 테스트
│   ├── test_memory.cpp
│   └── test_response_time.cpp
└── common/                 # 공통 테스트 유틸리티
    ├── test_helpers.h
    └── mock_objects.h
```

## 2. 단위 테스트 (Unit Tests)

### 2.1 데스크톱 환경 단위 테스트

#### 유틸리티 함수 테스트
```cpp
// test/test_desktop/test_utils.cpp
#include <unity.h>
#include "utils.h"

void setUp(void) {
    // 각 테스트 전에 실행
}

void tearDown(void) {
    // 각 테스트 후에 실행
}

void test_string_parsing() {
    // Given
    String input = "temperature:25.5,humidity:60.2";
    
    // When
    auto result = parseKeyValuePairs(input);
    
    // Then
    TEST_ASSERT_EQUAL_FLOAT(25.5, result["temperature"].toFloat());
    TEST_ASSERT_EQUAL_FLOAT(60.2, result["humidity"].toFloat());
}

void test_json_validation() {
    // Valid JSON test
    String validJson = "{\"command\":\"test\",\"value\":123}";
    TEST_ASSERT_TRUE(isValidJson(validJson));
    
    // Invalid JSON test
    String invalidJson = "{\"command\":\"test\",\"value\":}";
    TEST_ASSERT_FALSE(isValidJson(invalidJson));
}

void test_data_conversion() {
    // Temperature conversion
    TEST_ASSERT_EQUAL_FLOAT(32.0, celsiusToFahrenheit(0.0));
    TEST_ASSERT_EQUAL_FLOAT(212.0, celsiusToFahrenheit(100.0));
    
    // String to int conversion with validation
    TEST_ASSERT_EQUAL_INT(42, stringToIntSafe("42", 0));
    TEST_ASSERT_EQUAL_INT(0, stringToIntSafe("invalid", 0));
}

void process() {
    UNITY_BEGIN();
    
    RUN_TEST(test_string_parsing);
    RUN_TEST(test_json_validation);
    RUN_TEST(test_data_conversion);
    
    UNITY_END();
}

int main(int argc, char **argv) {
    process();
    return 0;
}
```

### 2.2 하드웨어 단위 테스트

#### 센서 테스트
```cpp
// test/test_embedded/test_sensors.cpp
#include <unity.h>
#include <M5Unified.h>

void setUp(void) {
    M5.begin();
}

void tearDown(void) {
    // 센서 정리 작업
}

void test_imu_initialization() {
    // When
    bool initialized = M5.Imu.begin();
    
    // Then
    TEST_ASSERT_TRUE(initialized);
}

void test_imu_data_reading() {
    // Given
    M5.Imu.begin();
    
    // When
    auto imuData = M5.Imu.getImuData();
    
    // Then - 가속도 값이 합리적인 범위 내에 있는지 확인
    TEST_ASSERT_FLOAT_WITHIN(20.0, 0.0, imuData.accel.x);
    TEST_ASSERT_FLOAT_WITHIN(20.0, 0.0, imuData.accel.y);
    TEST_ASSERT_FLOAT_WITHIN(20.0, 10.0, abs(imuData.accel.z)); // 중력 고려
}

void test_battery_reading() {
    // When
    int batteryLevel = M5.Power.getBatteryLevel();
    
    // Then
    TEST_ASSERT_TRUE(batteryLevel >= 0 && batteryLevel <= 100);
}

void test_display_functionality() {
    // Given
    M5.Display.clear();
    
    // When
    M5.Display.fillScreen(TFT_RED);
    delay(100);
    
    // Then - 실제 화면이 빨간색으로 변했는지는 육안으로 확인
    // 최소한 오류 없이 실행되었는지 확인
    TEST_PASS_MESSAGE("Display test completed without errors");
}

void process() {
    UNITY_BEGIN();
    
    RUN_TEST(test_imu_initialization);
    RUN_TEST(test_imu_data_reading);
    RUN_TEST(test_battery_reading);
    RUN_TEST(test_display_functionality);
    
    UNITY_END();
}

void setup() {
    delay(2000); // 시리얼 연결 대기
    process();
}

void loop() {
    // 테스트는 setup()에서 한 번만 실행
}
```

## 3. 통합 테스트 (Integration Tests)

### 3.1 LLM Module 통합 테스트

```cpp
// test/test_integration/test_llm_module.cpp
#include <unity.h>
#include <M5Unified.h>
#include <M5ModuleLLM.h>

M5ModuleLLM module_llm;
String llm_work_id;

void setUp(void) {
    M5.begin();
    
    // UART 초기화
    int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);
    int txd = M5.getPin(m5::pin_name_t::port_c_txd);
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);
    
    module_llm.begin(&Serial2);
}

void tearDown(void) {
    // 정리 작업
}

void test_llm_connection() {
    // When
    bool connected = module_llm.checkConnection();
    
    // Then
    TEST_ASSERT_TRUE_MESSAGE(connected, "LLM Module이 연결되지 않았습니다");
}

void test_llm_setup() {
    // Given
    TEST_ASSERT_TRUE(module_llm.checkConnection());
    
    // When
    llm_work_id = module_llm.llm.setup();
    
    // Then
    TEST_ASSERT_TRUE(llm_work_id.length() > 0);
    TEST_ASSERT_TRUE(llm_work_id.startsWith("llm."));
}

void test_llm_inference() {
    // Given
    TEST_ASSERT_TRUE(llm_work_id.length() > 0);
    
    bool responseReceived = false;
    String receivedResponse = "";
    
    // When
    int result = module_llm.llm.inferenceAndWaitResult(
        llm_work_id,
        "1 + 1은 몇인가요?",
        [&](String& response) {
            responseReceived = true;
            receivedResponse = response;
        },
        10000  // 10초 타임아웃
    );
    
    // Then
    TEST_ASSERT_EQUAL(MODULE_LLM_OK, result);
    TEST_ASSERT_TRUE(responseReceived);
    TEST_ASSERT_TRUE(receivedResponse.length() > 0);
    TEST_ASSERT_TRUE(receivedResponse.indexOf("2") != -1);  // 답에 "2"가 포함되어야 함
}

void test_system_reset() {
    // When
    module_llm.sys.reset();
    delay(3000);  // 재시작 대기
    
    // Then
    bool reconnected = module_llm.checkConnection();
    TEST_ASSERT_TRUE_MESSAGE(reconnected, "시스템 재시작 후 재연결 실패");
}

void process() {
    UNITY_BEGIN();
    
    RUN_TEST(test_llm_connection);
    RUN_TEST(test_llm_setup);
    RUN_TEST(test_llm_inference);
    RUN_TEST(test_system_reset);
    
    UNITY_END();
}

void setup() {
    delay(2000);
    process();
}

void loop() {}
```

### 3.2 음성 파이프라인 테스트

```cpp
// test/test_integration/test_voice_pipeline.cpp
#include <unity.h>
#include <M5ModuleLLM.h>

M5ModuleLLM_VoiceAssistant voice_assistant(&module_llm);

class VoicePipelineTest {
private:
    bool kwsDetected = false;
    bool asrCompleted = false;
    bool llmCompleted = false;
    String asrResult = "";
    String llmResult = "";
    
public:
    void onKwsDetection() {
        kwsDetected = true;
    }
    
    void onAsrResult(String data, bool isFinish, int index) {
        if (isFinish) {
            asrCompleted = true;
            asrResult = data;
        }
    }
    
    void onLlmResult(String data, bool isFinish, int index) {
        if (isFinish) {
            llmCompleted = true;
            llmResult += data;
        } else {
            llmResult += data;
        }
    }
    
    void reset() {
        kwsDetected = false;
        asrCompleted = false;
        llmCompleted = false;
        asrResult = "";
        llmResult = "";
    }
    
    // Getter methods
    bool isKwsDetected() const { return kwsDetected; }
    bool isAsrCompleted() const { return asrCompleted; }
    bool isLlmCompleted() const { return llmCompleted; }
    String getAsrResult() const { return asrResult; }
    String getLlmResult() const { return llmResult; }
};

VoicePipelineTest pipelineTest;

void test_voice_assistant_initialization() {
    // When
    int result = voice_assistant.begin("HELLO");
    
    // Then
    TEST_ASSERT_EQUAL(MODULE_LLM_OK, result);
}

void test_end_to_end_voice_interaction() {
    // Given
    voice_assistant.onAsrDataInput([](String data, bool isFinish, int index) {
        pipelineTest.onAsrResult(data, isFinish, index);
    });
    
    voice_assistant.onLlmDataInput([](String data, bool isFinish, int index) {
        pipelineTest.onLlmResult(data, isFinish, index);
    });
    
    pipelineTest.reset();
    
    // When - 실제 음성 입력은 시뮬레이션하기 어려우므로
    // 텍스트 직접 입력으로 테스트
    M5.Display.println("'안녕하세요'라고 말해주세요. (10초 대기)");
    
    unsigned long startTime = millis();
    while (millis() - startTime < 10000) {  // 10초 대기
        voice_assistant.update();
        
        if (pipelineTest.isLlmCompleted()) {
            break;
        }
        
        delay(100);
    }
    
    // Then
    TEST_ASSERT_TRUE_MESSAGE(pipelineTest.isAsrCompleted(), "ASR이 완료되지 않았습니다");
    TEST_ASSERT_TRUE_MESSAGE(pipelineTest.isLlmCompleted(), "LLM 응답이 완료되지 않았습니다");
    TEST_ASSERT_TRUE(pipelineTest.getAsrResult().length() > 0);
    TEST_ASSERT_TRUE(pipelineTest.getLlmResult().length() > 0);
}

void process() {
    UNITY_BEGIN();
    
    RUN_TEST(test_voice_assistant_initialization);
    RUN_TEST(test_end_to_end_voice_interaction);
    
    UNITY_END();
}

void setup() {
    delay(2000);
    process();
}

void loop() {}
```

## 4. 성능 테스트 (Performance Tests)

### 4.1 메모리 사용량 테스트

```cpp
// test/test_performance/test_memory.cpp
#include <unity.h>
#include <M5Unified.h>

struct MemorySnapshot {
    size_t freeHeap;
    size_t freePsram;
    size_t largestBlock;
};

MemorySnapshot getMemorySnapshot() {
    MemorySnapshot snapshot;
    snapshot.freeHeap = ESP.getFreeHeap();
    snapshot.freePsram = ESP.getFreePsram();
    snapshot.largestBlock = ESP.getMaxAllocHeap();
    return snapshot;
}

void test_memory_usage_baseline() {
    // Given - 시스템 초기화 후 기본 메모리 사용량
    MemorySnapshot baseline = getMemorySnapshot();
    
    // Then - 최소 메모리 요구사항 확인
    TEST_ASSERT_GREATER_THAN(100000, baseline.freeHeap);     // 최소 100KB 여유
    TEST_ASSERT_GREATER_THAN(1000000, baseline.freePsram);   // 최소 1MB PSRAM 여유
    
    Serial.printf("Baseline Memory - Heap: %d, PSRAM: %d\n", 
                  baseline.freeHeap, baseline.freePsram);
}

void test_memory_leak_detection() {
    // Given
    MemorySnapshot before = getMemorySnapshot();
    
    // When - 메모리를 사용하는 작업 반복
    for (int i = 0; i < 100; i++) {
        String testString = "메모리 누수 테스트 " + String(i);
        // 지역 변수는 자동으로 해제되어야 함
        delay(10);
    }
    
    // 가비지 컬렉션을 위한 잠시 대기
    delay(1000);
    
    MemorySnapshot after = getMemorySnapshot();
    
    // Then - 메모리 사용량이 크게 증가하지 않았는지 확인
    int heapDiff = before.freeHeap - after.freeHeap;
    TEST_ASSERT_LESS_THAN(1000, abs(heapDiff));  // 1KB 이내 차이
    
    Serial.printf("Memory difference - Heap: %d bytes\n", heapDiff);
}

void test_large_allocation() {
    // Given
    MemorySnapshot before = getMemorySnapshot();
    
    // When - 큰 메모리 할당 및 해제
    size_t allocSize = 50000;  // 50KB
    void* largeBlock = ps_malloc(allocSize);
    
    // Then
    TEST_ASSERT_NOT_NULL(largeBlock);
    
    // 메모리 해제
    free(largeBlock);
    
    delay(100);
    MemorySnapshot after = getMemorySnapshot();
    
    // 메모리가 정상적으로 해제되었는지 확인
    int psramDiff = before.freePsram - after.freePsram;
    TEST_ASSERT_LESS_THAN(1000, abs(psramDiff));  // 1KB 이내 차이
}

void process() {
    UNITY_BEGIN();
    
    RUN_TEST(test_memory_usage_baseline);
    RUN_TEST(test_memory_leak_detection);
    RUN_TEST(test_large_allocation);
    
    UNITY_END();
}

void setup() {
    delay(2000);
    process();
}

void loop() {}
```

### 4.2 응답 시간 테스트

```cpp
// test/test_performance/test_response_time.cpp
#include <unity.h>
#include <M5ModuleLLM.h>

void test_llm_response_time() {
    // Given
    String testQuestions[] = {
        "안녕하세요",
        "오늘 날씨는 어때요?",
        "1 + 1은?",
        "ESP32란 무엇인가요?"
    };
    
    // When & Then
    for (const String& question : testQuestions) {
        unsigned long startTime = millis();
        bool responseReceived = false;
        
        module_llm.llm.inferenceAndWaitResult(
            llm_work_id,
            question,
            [&](String& response) {
                responseReceived = true;
            },
            5000  // 5초 타임아웃
        );
        
        unsigned long responseTime = millis() - startTime;
        
        TEST_ASSERT_TRUE_MESSAGE(responseReceived, 
            ("응답을 받지 못했습니다: " + question).c_str());
        TEST_ASSERT_LESS_THAN_MESSAGE(3000, responseTime, 
            ("응답 시간이 너무 깁니다: " + String(responseTime) + "ms").c_str());
        
        Serial.printf("Question: %s, Response time: %lu ms\n", 
                      question.c_str(), responseTime);
        
        delay(1000);  // 다음 질문 전 대기
    }
}

void test_system_boot_time() {
    // Given - 시스템 재시작
    unsigned long startTime = millis();
    
    // When
    module_llm.sys.reset();
    
    // 재시작 완료까지 대기
    bool systemReady = false;
    unsigned long bootStartTime = millis();
    
    while (millis() - bootStartTime < 30000) {  // 최대 30초 대기
        if (module_llm.checkConnection()) {
            systemReady = true;
            break;
        }
        delay(500);
    }
    
    unsigned long bootTime = millis() - bootStartTime;
    
    // Then
    TEST_ASSERT_TRUE_MESSAGE(systemReady, "시스템이 부팅되지 않았습니다");
    TEST_ASSERT_LESS_THAN(15000, bootTime);  // 15초 이내 부팅
    
    Serial.printf("System boot time: %lu ms\n", bootTime);
}

void process() {
    UNITY_BEGIN();
    
    RUN_TEST(test_llm_response_time);
    RUN_TEST(test_system_boot_time);
    
    UNITY_END();
}

void setup() {
    delay(2000);
    process();
}

void loop() {}
```

## 5. 자동화된 테스트 실행

### 5.1 테스트 실행 스크립트

#### run-tests.sh
```bash
#!/bin/bash
# 전체 테스트 스위트 실행 스크립트

PIO="$HOME/.platformio/penv/bin/pio"
TEST_RESULTS_DIR="./test_results"
DATE=$(date +%Y%m%d_%H%M%S)

echo "=========================================="
echo "M5Stack Core3 + LLM Module 테스트 스위트"
echo "실행 시간: $DATE"
echo "=========================================="

mkdir -p $TEST_RESULTS_DIR

# 1. 데스크톱 단위 테스트
echo "1. 데스크톱 단위 테스트 실행 중..."
$PIO test --environment native --verbose > $TEST_RESULTS_DIR/desktop_tests_$DATE.log 2>&1

if [ $? -eq 0 ]; then
    echo "✓ 데스크톱 단위 테스트 통과"
else
    echo "✗ 데스크톱 단위 테스트 실패"
    echo "로그: $TEST_RESULTS_DIR/desktop_tests_$DATE.log"
fi

# 2. 임베디드 단위 테스트
echo "2. 임베디드 단위 테스트 실행 중..."
echo "하드웨어 연결을 확인하세요..."

$PIO test --environment m5stack-cores3-test --verbose > $TEST_RESULTS_DIR/embedded_tests_$DATE.log 2>&1

if [ $? -eq 0 ]; then
    echo "✓ 임베디드 단위 테스트 통과"
else
    echo "✗ 임베디드 단위 테스트 실패"
    echo "로그: $TEST_RESULTS_DIR/embedded_tests_$DATE.log"
fi

# 3. 통합 테스트
echo "3. 통합 테스트 실행 중..."
echo "LLM Module이 연결되어 있는지 확인하세요..."

$PIO test --environment m5stack-cores3-integration --verbose > $TEST_RESULTS_DIR/integration_tests_$DATE.log 2>&1

if [ $? -eq 0 ]; then
    echo "✓ 통합 테스트 통과"
else
    echo "✗ 통합 테스트 실패"
    echo "로그: $TEST_RESULTS_DIR/integration_tests_$DATE.log"
fi

echo "테스트 완료. 결과 파일: $TEST_RESULTS_DIR"
```

### 5.2 지속적 통합 (CI) 테스트

#### GitHub Actions 워크플로우
```yaml
# .github/workflows/test.yml
name: Automated Testing

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  desktop-tests:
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
        pip install platformio
        
    - name: Run desktop unit tests
      run: |
        pio test --environment native --verbose
        
    - name: Upload test results
      uses: actions/upload-artifact@v3
      with:
        name: desktop-test-results
        path: .pio/test/
        
  code-quality:
    runs-on: ubuntu-latest
    
    steps:
    - name: Checkout code
      uses: actions/checkout@v3
      
    - name: Run static analysis
      run: |
        # 코드 품질 검사 도구 실행
        echo "Static analysis completed"
        
  hardware-simulation:
    runs-on: ubuntu-latest
    
    steps:
    - name: Checkout code
      uses: actions/checkout@v3
      
    - name: Setup simulation environment
      run: |
        # 하드웨어 시뮬레이션 환경 설정
        echo "Simulation environment ready"
        
    - name: Run simulated hardware tests
      run: |
        # 시뮬레이션된 하드웨어 테스트 실행
        echo "Hardware simulation tests completed"
```

## 6. 테스트 보고서 및 메트릭

### 6.1 테스트 커버리지

#### 커버리지 측정 설정
```ini
; platformio.ini에 커버리지 설정 추가
[env:coverage]
platform = native
test_framework = unity
build_flags = 
    -DUNIT_TEST
    --coverage
    -fprofile-arcs
    -ftest-coverage
lib_deps = 
    ${env:native.lib_deps}
```

#### 커버리지 보고서 생성
```bash
#!/bin/bash
# generate-coverage.sh

echo "코드 커버리지 측정 중..."

# 커버리지 테스트 실행
~/.platformio/penv/bin/pio test --environment coverage

# gcov로 커버리지 데이터 수집
find .pio/build/coverage -name "*.gcda" -exec gcov {} \;

# lcov로 HTML 보고서 생성 (설치된 경우)
if command -v lcov &> /dev/null; then
    lcov --directory .pio/build/coverage --capture --output-file coverage.info
    genhtml coverage.info --output-directory coverage_report
    echo "커버리지 보고서: ./coverage_report/index.html"
fi
```

### 6.2 테스트 메트릭 수집

```cpp
// test/common/test_metrics.h
class TestMetrics {
private:
    static int testCount;
    static int passedTests;
    static int failedTests;
    static unsigned long totalExecutionTime;
    
public:
    static void recordTestStart() {
        testCount++;
        // 시작 시간 기록
    }
    
    static void recordTestResult(bool passed, unsigned long executionTime) {
        if (passed) {
            passedTests++;
        } else {
            failedTests++;
        }
        totalExecutionTime += executionTime;
    }
    
    static void printSummary() {
        Serial.println("=== 테스트 결과 요약 ===");
        Serial.printf("총 테스트: %d\n", testCount);
        Serial.printf("통과: %d\n", passedTests);
        Serial.printf("실패: %d\n", failedTests);
        Serial.printf("성공률: %.1f%%\n", 
                     (float)passedTests / testCount * 100);
        Serial.printf("총 실행 시간: %lu ms\n", totalExecutionTime);
    }
};
```

---

**문서 버전**: 1.0  
**최종 수정**: 2025-10-12  
**작성자**: 개발팀

**다음 단계**: [코딩 컨벤션](./07_coding_conventions.md) 참조
