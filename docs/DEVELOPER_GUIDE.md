# 🚀 M5Stack Core3 + LLM Module 개발 가이드

## 📖 목차
1. [프로젝트 소개](#프로젝트-소개)
2. [개발 환경 이해](#개발-환경-이해)
3. [프로젝트 구조](#프로젝트-구조)
4. [코드 구조 분석](#코드-구조-분석)
5. [개발 워크플로우](#개발-워크플로우)
6. [커스터마이징 가이드](#커스터마이징-가이드)
7. [디버깅 방법](#디버깅-방법)
8. [FAQ](#faq)

---

## 🎯 프로젝트 소개

### 이 프로젝트는 무엇인가요?
이 프로젝트는 **M5Stack Core3**와 **LLM Module**을 결합하여 오프라인 AI 어시스턴트를 만드는 임베디드 프로젝트입니다.

**프론트엔드/백엔드 개발과의 차이점:**
- **웹 개발**: 브라우저에서 실행되는 JavaScript/HTML/CSS
- **서버 개발**: 클라우드/서버에서 실행되는 Python/Node.js 등
- **임베디드 개발**: 작은 하드웨어 장치에서 직접 실행되는 C++ 코드

### 사용되는 기술 스택
- **하드웨어**: M5Stack Core3 (ESP32-S3 마이크로컨트롤러)
- **플랫폼**: PlatformIO (Arduino Framework)
- **언어**: C++ (Arduino 스타일)
- **AI 모듈**: LLM Module (오프라인 AI 추론)

---

## 🔧 개발 환경 이해

### PlatformIO란?
**웹 개발의 npm/yarn**과 비슷한 역할을 합니다:
- **npm**: Node.js 패키지 관리 및 빌드
- **PlatformIO**: 임베디드 라이브러리 관리 및 빌드

### Arduino Framework란?
**Express.js나 Django**처럼 개발을 쉽게 해주는 프레임워크입니다:
- 복잡한 하드웨어 제어를 간단한 함수로 제공
- `setup()`, `loop()` 구조로 프로그램 흐름 제어

### ESP32-S3 마이크로컨트롤러란?
**매우 작은 컴퓨터**라고 생각하면 됩니다:
- **RAM**: 320KB (일반 컴퓨터의 수천분의 1)
- **CPU**: 240MHz 듀얼코어 (스마트폰보다 느림)
- **특징**: WiFi, Bluetooth, GPIO 핀으로 센서/액추에이터 제어

---

## 📁 프로젝트 구조

```
M5Stack-LLM-Project/
├── src/                    # 메인 소스 코드 (백엔드의 app.py와 비슷)
│   └── main.cpp           # 프로그램 진입점
├── include/               # 헤더 파일 (C++의 interface 역할)
├── lib/                   # 프로젝트 전용 라이브러리
├── platformio.ini         # 프로젝트 설정 파일 (package.json과 비슷)
├── README.md             # 사용자 가이드
├── DEVELOPER_GUIDE.md    # 이 파일 (개발자 가이드)
├── upload.sh            # 빌드/업로드 스크립트
├── monitor.sh           # 모니터링 스크립트
└── .pio/               # 빌드 결과물 (node_modules와 비슷)
```

### 핵심 파일 설명

#### 1. `platformio.ini` - 프로젝트 설정
```ini
[env:m5stack-cores3]
platform = espressif32          # 플랫폼 (Node.js 버전과 비슷)
board = m5stack-cores3          # 타겟 하드웨어
framework = arduino             # 사용할 프레임워크

lib_deps =                      # 의존성 라이브러리 (package.json의 dependencies)
    m5stack/M5Unified
    m5stack/M5Module-LLM
    bblanchon/ArduinoJson
```

#### 2. `src/main.cpp` - 메인 프로그램
```cpp
#include <Arduino.h>        // 기본 라이브러리 (import와 비슷)
#include <M5Unified.h>      // M5Stack 라이브러리
#include <M5ModuleLLM.h>    // LLM 모듈 라이브러리

void setup() {              // 초기화 함수 (한 번만 실행)
    // 하드웨어 초기화
}

void loop() {               // 메인 루프 (무한 반복)
    // 실제 작업 수행
}
```

---

## 🧩 코드 구조 분석

### 전역 변수 선언
```cpp
M5ModuleLLM module_llm;     // LLM 모듈 객체 (API 클라이언트와 비슷)
String llm_work_id;         // LLM 작업 ID (세션 ID와 비슷)
```

### setup() 함수 - 초기화 로직
**웹 앱의 서버 시작 로직과 비슷합니다:**

```cpp
void setup() {
    // 1. 하드웨어 초기화 (서버 시작과 비슷)
    M5.begin();
    
    // 2. 화면 설정 (UI 초기화와 비슷)
    M5.Display.setTextSize(2);
    M5.Display.println("Starting...");
    
    // 3. 통신 설정 (DB 연결과 비슷)
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);
    
    // 4. LLM 모듈 연결 (외부 API 연결과 비슷)
    module_llm.begin(&Serial2);
    
    // 5. 연결 확인 (헬스체크와 비슷)
    while (!module_llm.checkConnection()) {
        delay(1000);
    }
    
    // 6. LLM 작업 시작 (세션 생성과 비슷)
    llm_work_id = module_llm.llm.setup();
}
```

### loop() 함수 - 메인 로직
**웹 앱의 요청 처리 루프와 비슷합니다:**

```cpp
void loop() {
    // 1. 질문 생성 (요청 데이터 준비)
    std::string question = "What is 1 + 1?";
    
    // 2. 화면에 질문 표시 (클라이언트에 응답)
    M5.Display.print("Q: " + question);
    
    // 3. LLM에 질문 전송 및 응답 대기 (API 호출)
    module_llm.llm.inferenceAndWaitResult(llm_work_id, question.c_str(), 
        [](String& result) {
            // 4. 응답을 화면에 표시 (결과 반환)
            M5.Display.print("A: " + result);
        }
    );
    
    // 5. 다음 질문까지 대기 (다음 요청까지 대기)
    delay(3000);
}
```

---

## ⚡ 개발 워크플로우

### 1. 개발 환경 확인
```bash
# 1. 프로젝트 폴더로 이동
cd /home/siusiu/PlatformIO1

# 2. PlatformIO 설치 확인
~/.platformio/penv/bin/pio --version
```

### 2. 코드 수정
- **주요 파일**: `src/main.cpp`
- **에디터**: VS Code, Vim, 또는 원하는 텍스트 에디터
- **언어**: C++ (Arduino 스타일)

### 3. 빌드 및 테스트
```bash
# 1. 코드 컴파일 (npm run build와 비슷)
~/.platformio/penv/bin/pio run

# 2. 하드웨어에 업로드 (배포와 비슷)
~/.platformio/penv/bin/pio run --target upload

# 3. 실시간 로그 확인 (서버 로그 확인과 비슷)
~/.platformio/penv/bin/pio device monitor --filter time

# 또는 편의 스크립트 사용
./upload.sh    # 빌드 + 업로드 + 모니터
./monitor.sh   # 모니터만 실행
```

### 4. 디버깅
- **시리얼 모니터**: 콘솔 로그와 비슷
- **LED/화면**: 시각적 피드백
- **단계별 테스트**: 각 기능을 개별적으로 확인

---

## 🛠️ 커스터마이징 가이드

### 질문 내용 변경하기

**기존 코드 (main.cpp 74-86줄):**
```cpp
switch (question_number % 3) {
    case 0:
        question = "What is " + std::to_string(question_number) + " + " + 
                  std::to_string(question_number) + " equal to?";
        break;
    case 1:
        question = "Tell me a fun fact about the number " + std::to_string(question_number);
        break;
    case 2:
        question = "What is the square of " + std::to_string(question_number) + "?";
        break;
}
```

**커스터마이징 예시:**
```cpp
// 예시 1: 간단한 고정 질문
std::string questions[] = {
    "오늘 날씨는 어때?",
    "좋은 하루 보내는 방법은?",
    "프로그래밍 공부 방법은?"
};
std::string question = questions[question_number % 3];

// 예시 2: 사용자 관심사 반영
switch (question_number % 4) {
    case 0:
        question = "최신 기술 트렌드에 대해 알려줘";
        break;
    case 1:
        question = "건강한 식단에 대해 조언해줘";
        break;
    case 2:
        question = "취미 생활 추천해줘";
        break;
    case 3:
        question = "효율적인 공부 방법은?";
        break;
}
```

### 화면 표시 방식 변경하기

**텍스트 크기 변경:**
```cpp
void setup() {
    M5.Display.setTextSize(3);  // 1~5 (기본값: 2)
}
```

**색상 변경:**
```cpp
// 질문 색상
M5.Display.setTextColor(TFT_BLUE);    // 파란색
M5.Display.setTextColor(TFT_RED);     // 빨간색
M5.Display.setTextColor(TFT_WHITE);   // 흰색

// 답변 색상
M5.Display.setTextColor(TFT_CYAN);    // 청록색
M5.Display.setTextColor(TFT_MAGENTA); // 자홍색
```

**화면 레이아웃 변경:**
```cpp
void loop() {
    // 상단에 제목 고정
    M5.Display.setCursor(0, 0);
    M5.Display.setTextColor(TFT_WHITE);
    M5.Display.println("=== AI 어시스턴트 ===");
    
    // 질문/답변 영역
    M5.Display.setCursor(0, 50);
    M5.Display.setTextColor(TFT_GREEN);
    M5.Display.println("Q: " + question);
    
    M5.Display.setCursor(0, 100);
    M5.Display.setTextColor(TFT_YELLOW);
    M5.Display.println("A: ");
}
```

### 질문 간격 조정하기

```cpp
void loop() {
    // ... 질문/답변 로직 ...
    
    // 대기 시간 변경 (밀리초 단위)
    delay(5000);    // 5초 대기 (기본값: 3000)
    delay(1000);    // 1초 대기 (빠른 테스트용)
    delay(10000);   // 10초 대기 (느린 진행)
}
```

### 새로운 기능 추가하기

**예시 1: 시간 표시 기능**
```cpp
void setup() {
    // 기존 초기화 코드...
    
    // WiFi 연결 (필요시)
    WiFi.begin("your_wifi_name", "your_password");
}

void loop() {
    // 현재 시간 표시
    M5.Display.setCursor(200, 0);
    M5.Display.setTextColor(TFT_WHITE);
    M5.Display.printf("%02d:%02d:%02d", hour(), minute(), second());
    
    // 기존 질문/답변 로직...
}
```

**예시 2: 버튼 입력 기능**
```cpp
void loop() {
    // 버튼 A 누르면 질문 스킵
    if (M5.BtnA.wasPressed()) {
        M5.Display.println("질문을 건너뜁니다...");
        return;  // 현재 loop() 종료하고 다시 시작
    }
    
    // 버튼 B 누르면 프로그램 일시정지
    if (M5.BtnB.wasPressed()) {
        M5.Display.println("일시정지... 아무 버튼이나 누르세요");
        while (!M5.BtnA.wasPressed() && !M5.BtnB.wasPressed() && !M5.BtnC.wasPressed()) {
            M5.update();
            delay(100);
        }
    }
    
    // 기존 질문/답변 로직...
}
```

---

## 🐛 디버깅 방법

### 1. 시리얼 모니터 활용

**디버그 출력 추가:**
```cpp
void setup() {
    Serial.begin(115200);  // 시리얼 통신 시작
    Serial.println("=== 디버그 시작 ===");
    
    // 각 단계별 상태 출력
    Serial.println("1. M5Stack 초기화...");
    M5.begin();
    Serial.println("   완료!");
    
    Serial.println("2. LLM 모듈 연결...");
    module_llm.begin(&Serial2);
    Serial.println("   완료!");
}

void loop() {
    Serial.printf("질문 #%d 준비 중...\n", question_number);
    
    // 질문 전송 전
    Serial.println("LLM에 질문 전송 중...");
    
    module_llm.llm.inferenceAndWaitResult(llm_work_id, question.c_str(), 
        [](String& result) {
            Serial.println("LLM 응답 받음: " + result);
        }
    );
}
```

### 2. 단계별 테스트

**기본 하드웨어 테스트:**
```cpp
void setup() {
    M5.begin();
    
    // 화면 테스트
    M5.Display.println("화면 테스트 성공!");
    
    // 버튼 테스트
    M5.Display.println("버튼 A를 눌러보세요");
}

void loop() {
    M5.update();
    
    if (M5.BtnA.wasPressed()) {
        M5.Display.println("버튼 A 작동!");
    }
    if (M5.BtnB.wasPressed()) {
        M5.Display.println("버튼 B 작동!");
    }
    if (M5.BtnC.wasPressed()) {
        M5.Display.println("버튼 C 작동!");
    }
    
    delay(100);
}
```

**LLM 모듈 연결 테스트:**
```cpp
void setup() {
    M5.begin();
    
    // UART 연결 테스트
    int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);
    int txd = M5.getPin(m5::pin_name_t::port_c_txd);
    
    Serial.printf("RX 핀: %d, TX 핀: %d\n", rxd, txd);
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);
    
    module_llm.begin(&Serial2);
    
    // 연결 상태 체크
    if (module_llm.checkConnection()) {
        Serial.println("✅ LLM 모듈 연결 성공!");
        M5.Display.println("LLM 연결 OK");
    } else {
        Serial.println("❌ LLM 모듈 연결 실패!");
        M5.Display.println("LLM 연결 실패");
    }
}
```

### 3. 일반적인 문제 해결

**문제 1: 컴파일 에러**
```bash
# 에러 메시지 확인
~/.platformio/penv/bin/pio run --verbose

# 라이브러리 재설치
rm -rf .pio/libdeps
~/.platformio/penv/bin/pio run
```

**문제 2: 업로드 실패**
```bash
# 포트 확인
~/.platformio/penv/bin/pio device list

# 권한 문제 해결
sudo usermod -a -G dialout $USER
# 로그아웃 후 재로그인 필요
```

**문제 3: LLM 모듈 연결 안됨**
```cpp
// 연결 상태 디버깅
void setup() {
    // ... 기본 초기화 ...
    
    Serial.println("LLM 연결 테스트 시작...");
    
    for (int i = 0; i < 10; i++) {
        if (module_llm.checkConnection()) {
            Serial.printf("시도 %d: 연결 성공!\n", i+1);
            break;
        } else {
            Serial.printf("시도 %d: 연결 실패\n", i+1);
            delay(1000);
        }
    }
}
```

---

## ❓ FAQ

### Q1: 어떻게 질문을 한국어로 바꾸나요?
**A1:** `main.cpp`의 질문 생성 부분을 수정하세요:
```cpp
question = "안녕하세요! 오늘 기분은 어떠세요?";
```

### Q2: 응답 속도를 빠르게 할 수 있나요?
**A2:** LLM 모듈의 처리 속도는 하드웨어 성능에 의존합니다. 대신 질문을 간단하게 만들거나 대기 시간을 줄일 수 있습니다:
```cpp
delay(1000);  // 3000에서 1000으로 줄임
```

### Q3: 여러 개의 질문을 동시에 처리할 수 있나요?
**A3:** ESP32는 싱글스레드 환경이므로 순차 처리만 가능합니다. 하지만 질문 큐를 만들 수 있습니다:
```cpp
std::vector<std::string> question_queue = {
    "질문 1",
    "질문 2", 
    "질문 3"
};
```

### Q4: 에러가 발생하면 어떻게 디버깅하나요?
**A4:** 시리얼 모니터를 사용하세요:
```bash
~/.platformio/penv/bin/pio device monitor --filter time
```

### Q5: 다른 센서를 추가할 수 있나요?
**A5:** 네! M5Stack의 다른 포트를 사용하여 센서를 연결할 수 있습니다:
```cpp
// 온도 센서 예시 (Port A)
#include <M5_ENV.h>
SHT30 sht30;

void setup() {
    sht30.init();
}

void loop() {
    float temperature = sht30.cTemp;
    question = "현재 온도는 " + String(temperature) + "도입니다. 이에 대해 어떻게 생각하세요?";
}
```

### Q6: WiFi를 연결해서 인터넷 데이터를 사용할 수 있나요?
**A6:** 네! WiFi 라이브러리를 추가하면 됩니다:
```cpp
#include <WiFi.h>

void setup() {
    WiFi.begin("your_wifi_name", "your_password");
    while (WiFi.status() != WL_CONNECTED) {
        delay(1000);
        Serial.println("WiFi 연결 중...");
    }
}
```

---

## 🎓 다음 단계

1. **기본 예제 실행**: 현재 코드를 그대로 실행해보기
2. **질문 커스터마이징**: 본인만의 질문으로 변경해보기  
3. **화면 디자인 변경**: 색상, 크기, 레이아웃 수정해보기
4. **새로운 기능 추가**: 버튼, 센서, WiFi 등 활용해보기
5. **고급 기능 구현**: 음성 인식, 이미지 처리 등 도전해보기

**Happy Coding! 🚀**

---

*이 가이드에 대한 질문이나 개선 사항이 있다면 언제든지 말씀해주세요!*
