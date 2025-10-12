# 🚀 M5Stack Core3 + LLM Module 개발 가이드 - Part 1: 기본 개념과 환경 이해

## 📖 목차
1. [프로젝트 소개](#프로젝트-소개)
2. [개발 환경 이해](#개발-환경-이해)
3. [하드웨어 사양과 특징](#하드웨어-사양과-특징)
4. [프로젝트 구조 분석](#프로젝트-구조-분석)
5. [다음 파트로](#다음-파트로)

---

## 🎯 프로젝트 소개

### 이 프로젝트는 무엇인가요?
이 프로젝트는 **M5Stack Core3**와 **LLM Module**을 결합하여 **오프라인 AI 어시스턴트**를 만드는 임베디드 프로젝트입니다.

### 웹 개발과 임베디드 개발의 차이점

| 구분 | 웹 개발 | 임베디드 개발 |
|------|---------|---------------|
| **실행 환경** | 브라우저/서버 | 마이크로컨트롤러 |
| **메모리** | GB 단위 | KB~MB 단위 |
| **언어** | JavaScript, Python, Java | C, C++ |
| **디버깅** | 브라우저 DevTools | 시리얼 모니터, LED |
| **배포** | 클라우드/서버 | 펌웨어 플래시 |
| **네트워크** | 항상 연결 | 선택적 연결 |
| **전원 관리** | 신경쓰지 않음 | 매우 중요 |

### 사용되는 기술 스택
- **하드웨어**: M5Stack Core3 (ESP32-S3 마이크로컨트롤러)
- **개발 환경**: PlatformIO (크로스 플랫폼 빌드 시스템)
- **프레임워크**: Arduino Framework
- **언어**: C++ (Arduino 스타일)
- **AI 모듈**: LLM Module (오프라인 AI 추론)

---

## 🔧 개발 환경 이해

### PlatformIO란?
**웹 개발의 npm/yarn**과 비슷한 역할을 합니다:

| npm/yarn (웹) | PlatformIO (임베디드) |
|---------------|----------------------|
| `package.json` | `platformio.ini` |
| `npm install` | `pio lib install` |
| `npm run build` | `pio run` |
| `npm run start` | `pio run --target upload` |
| `node_modules/` | `.pio/libdeps/` |

### Arduino Framework란?
**Express.js나 Django**처럼 개발을 쉽게 해주는 프레임워크입니다:

```cpp
// Arduino의 기본 구조 (웹 앱의 app.js와 비슷)
void setup() {
    // 서버 시작과 비슷한 초기화
    Serial.begin(115200);
    WiFi.begin("SSID", "password");
}

void loop() {
    // Express의 라우트 핸들러와 비슷한 메인 로직
    handleRequest();
    delay(1000);  // 다음 요청까지 대기
}
```

### C++ vs JavaScript 주요 차이점

#### 1. 메모리 관리
```cpp
// C++ - 수동 메모리 관리
char buffer[100];  // 스택에 100바이트 할당
char* ptr = malloc(100);  // 힙에 100바이트 할당
free(ptr);  // 수동으로 메모리 해제

// JavaScript - 자동 메모리 관리
let buffer = new Array(100);  // 가비지 컬렉터가 자동 관리
```

#### 2. 타입 시스템
```cpp
// C++ - 정적 타입
int number = 42;          // 컴파일 시점에 타입 결정
String text = "Hello";    // 타입 명시 필요

// JavaScript - 동적 타입
let number = 42;          // 런타임에 타입 결정
let text = "Hello";       // 타입 추론
```

#### 3. 함수 정의
```cpp
// C++ - 함수 시그니처 명시
int add(int a, int b) {
    return a + b;
}

// JavaScript - 유연한 함수 정의
function add(a, b) {
    return a + b;
}
```

---

## 💻 하드웨어 사양과 특징

### M5Stack Core3 상세 사양

#### 🔸 프로세서
- **CPU**: ESP32-S3 (듀얼코어 Xtensa LX7, 240MHz)
- **메모리**: 320KB SRAM + 8MB PSRAM
- **플래시**: 16MB
- **비교**: 스마트폰의 수천분의 1 성능, 하지만 전력 소모 극소

#### 🔸 디스플레이 및 입력
- **화면**: 2.0인치 IPS 터치스크린 (320x240)
- **터치**: 정전식 터치 (스마트폰과 동일한 방식)
- **버튼**: 전원, 리셋, 3개의 프로그래밍 가능 버튼

#### 🔸 센서 및 주변장치
```
내장 센서:
├── 카메라: GC0308 (0.3MP)
├── 근접센서: LTR-553ALS-WA
├── IMU: BMI270 (6축 가속도/자이로)
├── 지자기: BMM150
├── RTC: BM8563 (실시간 시계)
└── 마이크: 듀얼 마이크 (ES7210 코덱)

오디오:
├── 스피커: 1W (AW88298 앰프)
└── 마이크: 스테레오 입력

저장장치:
├── microSD 카드 슬롯 (최대 16GB)
└── 내장 플래시 16MB

전원 관리:
├── PMU: AXP2101 (고효율 전원 관리)
├── 배터리: 500mAh 리튬이온
└── 외부 전원: DC 12V (9-24V)
```

#### 🔸 연결성
- **WiFi**: 802.11 b/g/n (2.4GHz)
- **Bluetooth**: BLE 5.0
- **USB**: Type-C (OTG 지원)
- **확장**: Grove 커넥터 (I2C, UART, GPIO)

### LLM Module 상세 사양

#### 🔸 AI 프로세서
- **SoC**: AX630C (듀얼 Cortex-A53 1.2GHz)
- **NPU**: 3.2 TOPS @INT8 (AI 전용 처리기)
- **메모리**: 4GB LPDDR4 (1GB 사용자 + 3GB AI 가속)
- **저장소**: 32GB eMMC

#### 🔸 AI 기능
```
AI 모델 지원:
├── LLM: Qwen2.5-0.5B (현재), Qwen2.5-1.5B (예정)
├── VLM: InternVL2-1B (비전 + 언어)
├── TTS: MeloTTS (텍스트→음성)
├── ASR: Whisper (음성→텍스트)
├── KWS: 웨이크워드 감지
└── YOLO: 객체 감지

데이터 플로우:
음성 입력 → KWS → ASR → LLM → TTS → 음성 출력
     ↓
   시각 입력 → VLM → LLM → 텍스트 출력
```

#### 🔸 통신 및 인터페이스
- **주 통신**: UART (Core3와 연결)
- **디버깅**: USB OTG, ADB 지원
- **확장**: FPC 커넥터
- **전원**: 약 1.5W (저전력 설계)

---

## 📁 프로젝트 구조 분석

### 전체 프로젝트 구조
```
M5Stack-LLM-Project/
├── 📁 src/                     # 소스 코드 (백엔드의 src/와 비슷)
│   └── 📄 main.cpp            # 메인 프로그램 (app.js와 비슷)
├── 📁 include/                # 헤더 파일 (TypeScript의 .d.ts와 비슷)
│   └── 📄 README              # 헤더 파일 사용법
├── 📁 lib/                    # 프로젝트 전용 라이브러리
│   └── 📄 README              # 라이브러리 사용법
├── 📁 test/                   # 단위 테스트 (jest와 비슷)
├── 📁 .pio/                   # 빌드 결과물 (node_modules와 비슷)
│   ├── 📁 build/              # 컴파일된 바이너리
│   └── 📁 libdeps/            # 다운로드된 라이브러리
├── 📄 platformio.ini          # 프로젝트 설정 (package.json과 비슷)
├── 📄 README.md              # 사용자 가이드
├── 📄 DEVELOPER_GUIDE_*.md   # 개발자 가이드 (이 파일들)
├── 📄 upload.sh              # 빌드/업로드 스크립트
├── 📄 monitor.sh             # 모니터링 스크립트
└── 📄 .gitignore             # Git 무시 파일
```

### 핵심 파일 상세 분석

#### 1. `platformio.ini` - 프로젝트 설정
```ini
; package.json의 scripts 섹션과 비슷
[env:m5stack-cores3]
platform = espressif32          ; Node.js 버전과 비슷
board = m5stack-cores3          ; 타겟 하드웨어 지정
framework = arduino             ; Express.js와 비슷한 프레임워크

; package.json의 dependencies와 비슷
lib_deps =
    m5stack/M5Unified@^0.1.6    ; 버전 지정 (npm과 동일한 방식)
    m5stack/M5Module-LLM        ; latest 버전 사용
    bblanchon/ArduinoJson@^7.0.0

; webpack의 build 설정과 비슷
build_flags =
    -DESP32S3                   ; #define ESP32S3와 동일
    -DBOARD_HAS_PSRAM          ; 조건부 컴파일용 매크로
    -DCORE_DEBUG_LEVEL=5       ; 디버그 레벨 설정

; 업로드 및 모니터링 설정
upload_speed = 1500000          ; 업로드 속도 (baud rate)
monitor_speed = 115200          ; 시리얼 모니터 속도
monitor_filters = time          ; 타임스탬프 필터 적용
```

#### 2. `src/main.cpp` - 메인 프로그램 구조
```cpp
// Node.js의 require()와 비슷한 헤더 포함
#include <Arduino.h>           // 기본 Arduino 함수들
#include <M5Unified.h>         // M5Stack 하드웨어 제어
#include <M5ModuleLLM.h>       // LLM 모듈 API

// 전역 변수 (싱글톤 패턴과 비슷)
M5ModuleLLM module_llm;        // LLM API 클라이언트
String llm_work_id;            // 세션 ID 저장

// Express.js의 app.listen()과 비슷한 초기화
void setup() {
    // 하드웨어 초기화 (서버 시작과 비슷)
    M5.begin();
    
    // UI 초기화 (프론트엔드 렌더링과 비슷)
    M5.Display.setTextSize(2);
    M5.Display.println("Starting...");
    
    // 외부 서비스 연결 (DB 연결과 비슷)
    module_llm.begin(&Serial2);
    
    // 헬스체크 (API 연결 확인과 비슷)
    while (!module_llm.checkConnection()) {
        delay(1000);
    }
    
    // 세션 생성 (JWT 토큰 생성과 비슷)
    llm_work_id = module_llm.llm.setup();
}

// Express의 라우트 핸들러와 비슷한 메인 루프
void loop() {
    // 요청 데이터 준비
    static int question_number = 0;
    question_number++;
    
    // 비즈니스 로직 실행
    std::string question = generateQuestion(question_number);
    
    // 외부 API 호출 (fetch와 비슷)
    module_llm.llm.inferenceAndWaitResult(
        llm_work_id, 
        question.c_str(), 
        [](String& result) {  // 콜백 함수 (Promise.then과 비슷)
            displayResult(result);
        }
    );
    
    // 다음 요청까지 대기
    delay(3000);  // setTimeout(3000)과 비슷
}
```

### 라이브러리 의존성 이해

#### 주요 라이브러리 역할
```cpp
M5Unified Library:
├── M5.begin()           // 하드웨어 초기화 (React.createRoot()와 비슷)
├── M5.Display.*         // 화면 제어 (DOM 조작과 비슷)
├── M5.BtnA/B/C.*       // 버튼 이벤트 (addEventListener와 비슷)
├── M5.Speaker.*        // 오디오 출력 (Web Audio API와 비슷)
└── M5.Mic.*            // 마이크 입력 (getUserMedia와 비슷)

M5Module-LLM Library:
├── module_llm.begin()   // 연결 초기화 (DB connect와 비슷)
├── .sys.reset()        // 시스템 리셋 (서버 재시작과 비슷)
├── .llm.setup()        // LLM 세션 생성 (API 키 설정과 비슷)
├── .llm.inference()    // AI 추론 요청 (OpenAI API 호출과 비슷)
└── .kws/.asr/.tts.*    // 음성 처리 (Web Speech API와 비슷)

ArduinoJson Library:
├── JsonDocument doc     // JSON 객체 (JavaScript Object와 비슷)
├── doc["key"] = value   // 속성 설정 (obj.key = value와 동일)
└── serializeJson()      // JSON 직렬화 (JSON.stringify()와 비슷)
```

---

## 🔗 다음 파트로

이제 기본 개념을 이해했으니, 다음 파트에서는 실제 코딩 방법을 배워보겠습니다:

### Part 2: 코딩 기법과 패턴
- C++ 프로그래밍 패턴
- Arduino 코딩 컨벤션
- 메모리 관리 기법
- 에러 처리 방법

### Part 3: 하드웨어 제어와 API
- M5Stack 하드웨어 제어
- LLM Module API 활용
- 센서 데이터 처리
- 실시간 통신

### Part 4: 고급 기능과 최적화
- 전원 관리와 절전 모드
- WiFi/Bluetooth 활용
- 커스텀 기능 개발
- 성능 최적화

---

**다음 파일**: `DEVELOPER_GUIDE_PART2.md`에서 계속됩니다! 🚀
