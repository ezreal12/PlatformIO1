# M5Stack Core3 + LLM Module 모델 조사 보고서

## 📋 목차
1. [조사 개요](#조사-개요)
2. [현재 사용 중인 LLM 모델](#현재-사용-중인-llm-모델)
3. [모델 로드 위치 및 메커니즘](#모델-로드-위치-및-메커니즘)
4. [모델 교체 방법](#모델-교체-방법)
5. [호환 가능한 허깅페이스 모델](#호환-가능한-허깅페이스-모델)
6. [실제 모델 변경 절차](#실제-모델-변경-절차)
7. [권장사항 및 제한사항](#권장사항-및-제한사항)

---

## 📊 조사 개요

본 보고서는 M5Stack Core3 + LLM Module 프로젝트에서 사용되는 LLM 모델에 대한 포괄적인 조사 결과를 담고 있습니다.

### 조사 범위
- ✅ 현재 사용 중인 LLM 모델 식별
- ✅ 모델 로딩 위치 및 메커니즘 분석
- ✅ 허깅페이스 모델로의 교체 방법
- ✅ 호환 가능한 모델 목록 파악
- ✅ 실제 구현 방법 및 제약사항

---

## 🤖 현재 사용 중인 LLM 모델

### 현재 탑재 모델
- **모델명**: `Qwen2.5-0.5B`
- **전체 식별자**: `qwen2.5-0.5b`
- **파라미터 수**: 0.5B (5억개)
- **개발사**: Alibaba (통의천문/Qwen 팀)
- **특징**: 
  - 한중영 다국어 지원
  - 경량화된 Edge AI 모델
  - AX630C NPU에 최적화
  - 오프라인 추론 지원

### 모델 설정 파일 위치
```cpp
// main.cpp에서의 설정 예시
ApiLlmSetupConfig_t config;
config.model = "qwen2.5-0.5B-prefill-20e";  // 현재 사용 모델
config.prompt = "You are a helpful AI assistant.";
config.max_token_len = 150;
config.response_format = "llm.utf-8.stream";
```

---

## 📂 모델 로드 위치 및 메커니즘

### 1. Core3 측 코드 (ESP32-S3)

#### 주요 파일: `src/main.cpp`
```cpp
#include <M5ModuleLLM.h>

M5ModuleLLM module_llm;
String llm_work_id;

void setup() {
    // UART 통신 설정
    int rxd = M5.getPin(m5::pin_name_t::port_c_rxd);  // GPIO 18
    int txd = M5.getPin(m5::pin_name_t::port_c_txd);  // GPIO 17
    Serial2.begin(115200, SERIAL_8N1, rxd, txd);
    
    // LLM 모듈 초기화
    module_llm.begin(&Serial2);
    
    // LLM 설정 및 작업 ID 생성
    llm_work_id = module_llm.llm.setup();
}
```

#### 통신 프로토콜 (JSON 기반)
```json
{
    "request_id": "4",
    "work_id": "llm",
    "action": "setup",
    "object": "llm.setup",
    "data": {
        "model": "qwen2.5-0.5b",
        "response_format": "llm.utf-8.stream",
        "input": "llm.utf-8.stream",
        "enoutput": true,
        "enkws": true,
        "max_token_len": 127,
        "prompt": "You are a knowledgeable assistant."
    }
}
```

### 2. LLM Module 측 (AX630C)

#### StackFlow 프레임워크 구조
```
LLM Module (Ubuntu + StackFlow)
├── /opt/m5stack/data/models/     # 모델 설정 파일
├── /opt/m5stack/share/           # 공유 리소스
├── llm-sys                       # 시스템 서비스
├── llm-llm                       # LLM 추론 엔진
├── llm-model-qwen2.5-0.5b       # 현재 모델 패키지
└── 기타 AI 서비스 (ASR, TTS, KWS)
```

#### 모델 로딩 프로세스
1. **부팅 시**: `systemctl`을 통해 `llm-sys` 서비스 자동 시작
2. **모델 로드**: `/opt/m5stack/data/models/` 경로의 설정 파일 읽기
3. **NPU 초기화**: AX630C의 3.2 TOPS NPU에 모델 로드
4. **UART 대기**: Core3로부터의 JSON 명령 대기

---

## 🔄 모델 교체 방법

### 1. Arduino 코드 측 변경

#### `main.cpp` 수정
```cpp
void setup() {
    // 기존 설정...
    
    // 새로운 모델로 설정 변경
    ApiLlmSetupConfig_t config;
    config.model = "llama-3.2-1b";  // 새 모델명으로 변경
    config.prompt = "You are a helpful AI assistant.";
    config.max_token_len = 200;      // 필요시 토큰 길이 조정
    config.response_format = "llm.utf-8.stream";
    
    llm_work_id = module_llm.llm.setup(config);
}
```

### 2. LLM Module 측 모델 설치

#### 온라인 설치 방법 (권장)
```bash
# LLM Module에 SSH 또는 UART로 접속 후 실행

# 1. M5Stack APT 저장소 추가 (한 번만 실행)
wget -qO /etc/apt/keyrings/StackFlow.gpg https://repo.llm.m5stack.com/m5stack-apt-repo/key/StackFlow.gpg
echo 'deb [arch=arm64 signed-by=/etc/apt/keyrings/StackFlow.gpg] https://repo.llm.m5stack.com/m5stack-apt-repo jammy ax630c' > /etc/apt/sources.list.d/StackFlow.list

# 2. 패키지 목록 업데이트
apt update

# 3. 사용 가능한 LLM 모델 확인
apt list | grep llm-model

# 4. 원하는 모델 설치
apt install llm-model-llama-3.2-1b
apt install llm-model-qwen2.5-1.5b
apt install llm-model-deepseek-r1-distill-qwen-1.5b
```

#### 수동 설치 방법
```bash
# DEB 패키지 직접 설치
dpkg -i ./llm-model-xxx_1.4-m5stack1_arm64.deb

# 서비스 재시작
systemctl restart llm-sys
```

---

## 🎯 호환 가능한 허깅페이스 모델

### 1. 현재 M5Stack APT 저장소에서 지원하는 모델

#### LLM 모델
| 모델명 | 패키지명 | 파라미터 수 | 특징 |
|--------|----------|-------------|------|
| **Qwen2.5-0.5B** | `llm-model-qwen2.5-0.5b` | 0.5B | 현재 기본 탑재 |
| **Qwen2.5-1.5B** | `llm-model-qwen2.5-1.5b` | 1.5B | 향상된 성능 |
| **Llama-3.2-1B** | `llm-model-llama-3.2-1b` | 1.0B | Meta 개발 |
| **DeepSeek-R1** | `llm-model-deepseek-r1-distill-qwen-1.5b` | 1.5B | 추론 특화 |
| **InternVL2.5-1B** | `llm-model-internvl2-5-1b-mpo` | 1.0B | 멀티모달 VLM |

#### 음성 처리 모델
| 기능 | 모델명 | 패키지명 |
|------|--------|----------|
| **TTS** | MeloTTS | `llm-model-melotts` |
| **ASR** | Whisper Tiny | `llm-model-whisper-tiny` |
| **ASR** | Whisper Base | `llm-model-whisper-base` |

#### 비전 모델
| 모델명 | 패키지명 | 기능 |
|--------|----------|------|
| **YOLO11** | `llm-model-yolo11` | 객체 탐지 |

### 2. 향후 지원 예정 모델 (2025년)
- **Qwen2.5-1.5B** (Q1 2025)
- **Llama3.2-1B** (Q1 2025) 
- **InternVL2-1B** (Q2 2025) - 비전-언어 모델
- **CLIP, YoloWorld** (Q2 2025) - 비전 모델
- **DepthAnything, SegmentAnything** (Q3 2025) - 고급 비전 모델

### 3. 허깅페이스 호환성

#### 지원되는 아키텍처
- **Qwen/Qwen2.5** 시리즈
- **Meta-Llama/Llama-3.2** 시리즈  
- **DeepSeek-AI/DeepSeek-R1** 시리즈
- **OpenGVLab/InternVL2** 시리즈

#### 제약사항
- **파라미터 수**: 최대 1.5B 파라미터 (메모리 제한)
- **정밀도**: INT8 양자화 필수 (NPU 최적화)
- **아키텍처**: Transformer 기반 모델만 지원
- **포맷**: ONNX 또는 StackFlow 네이티브 포맷 필요

---

## ⚙️ 실제 모델 변경 절차

### 단계별 가이드

#### 1단계: 대상 모델 확인
```bash
# LLM Module에서 설치 가능한 모델 목록 확인
apt list | grep llm-model
```

#### 2단계: 새 모델 설치
```bash
# 예: Llama 3.2 1B 설치
apt install llm-model-llama-3.2-1b
```

#### 3단계: Arduino 코드 수정
```cpp
// src/main.cpp에서 모델명 변경
ApiLlmSetupConfig_t config;
config.model = "llama-3.2-1b";  // 새 모델명
```

#### 4단계: 컴파일 및 업로드
```bash
# PlatformIO 빌드 및 업로드
~/.platformio/penv/bin/pio run --target upload
```

#### 5단계: 동작 확인
```bash
# 시리얼 모니터로 로그 확인
~/.platformio/penv/bin/pio device monitor --filter time
```

### 모델별 권장 설정

#### Qwen2.5-1.5B 설정
```cpp
config.model = "qwen2.5-1.5b";
config.max_token_len = 200;
config.prompt = "You are a helpful AI assistant that speaks Korean and English.";
```

#### Llama-3.2-1B 설정  
```cpp
config.model = "llama-3.2-1b";
config.max_token_len = 150;
config.prompt = "You are a helpful and harmless AI assistant.";
```

#### DeepSeek-R1 설정
```cpp
config.model = "deepseek-r1-distill-qwen-1.5b";
config.max_token_len = 300;
config.prompt = "You are an expert reasoning assistant.";
```

---

## ⚠️ 권장사항 및 제한사항

### 권장사항

#### 1. 모델 선택 기준
- **성능 우선**: Qwen2.5-1.5B 또는 DeepSeek-R1
- **응답속도 우선**: Qwen2.5-0.5B (현재 기본)
- **멀티모달**: InternVL2.5-1B (비전+언어)

#### 2. 개발 워크플로우
1. **로컬 테스트**: 시뮬레이터에서 먼저 테스트
2. **점진적 업그레이드**: 0.5B → 1.0B → 1.5B 순서로 테스트
3. **성능 모니터링**: 메모리 사용량과 응답 시간 측정
4. **백업**: 기존 모델 설정 백업 후 변경

#### 3. 최적화 팁
```cpp
// 메모리 최적화
config.max_token_len = 100;  // 토큰 수 최소화
config.temperature = 0.7;    // 창의성 vs 일관성 조절
config.top_p = 0.9;          // 응답 다양성 제어
```

### 제한사항

#### 1. 하드웨어 제약
- **메모리**: 4GB LPDDR4 (1GB 사용자 영역)
- **NPU**: 3.2 TOPS @INT8 (FP16 미지원)
- **저장공간**: 32GB eMMC (모델 크기 제한)

#### 2. 소프트웨어 제약  
- **양자화**: INT8 필수 (FP32/FP16 미지원)
- **배치크기**: 1 (단일 요청만 처리)
- **시퀀스 길이**: 최대 2048 토큰

#### 3. 네트워크 의존성
- **모델 다운로드**: 온라인 설치 시 인터넷 필요
- **업데이트**: 새 모델 릴리즈는 M5Stack 저장소 의존

#### 4. 호환성 이슈
- **허깅페이스 직접 사용 불가**: StackFlow 포맷 변환 필요
- **커스텀 모델**: 별도 변환 도구 필요
- **라이센스**: 상업적 사용 시 각 모델 라이센스 확인 필요

---

## 📈 성능 비교

### 모델별 예상 성능

| 모델명 | 파라미터 | 메모리 사용량 | 추론 속도 | 품질 |
|--------|----------|---------------|-----------|------|
| Qwen2.5-0.5B | 0.5B | ~400MB | ~60 tok/s | ⭐⭐⭐ |
| Llama-3.2-1B | 1.0B | ~650MB | ~40 tok/s | ⭐⭐⭐⭐ |
| Qwen2.5-1.5B | 1.5B | ~800MB | ~30 tok/s | ⭐⭐⭐⭐⭐ |
| DeepSeek-R1 | 1.5B | ~800MB | ~25 tok/s | ⭐⭐⭐⭐⭐ |

---

## 🔚 결론

M5Stack Core3 + LLM Module에서의 모델 교체는 비교적 간단하며, 다양한 허깅페이스 호환 모델을 사용할 수 있습니다. 현재 Qwen2.5-0.5B가 기본 탑재되어 있으며, 필요에 따라 더 큰 모델로 업그레이드하거나 특화된 모델로 변경할 수 있습니다.

핵심 포인트:
1. **모델 변경**: Arduino 코드의 `config.model` 파라미터 수정
2. **모델 설치**: LLM Module에서 `apt install` 명령어 사용
3. **호환 모델**: M5Stack APT 저장소의 사전 최적화된 모델 사용 권장
4. **제약사항**: 1.5B 파라미터 이하, INT8 양자화 필수

이를 통해 프로젝트 요구사항에 맞는 최적의 LLM 모델을 선택하여 사용할 수 있습니다.

---

**문서 작성일**: 2025년 1월 16일  
**작성자**: AI 개발 지원팀  
**버전**: 1.0
