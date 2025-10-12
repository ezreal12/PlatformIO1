# M5Stack LLM Module GGUF 모델 지원 조사 보고서

## 📋 조사 개요

본 보고서는 M5Stack LLM Module에서 기본 탑재된 Qwen2.5-0.5B 모델 외에 다른 GGUF 형식의 모델 사용 가능성을 조사한 결과입니다.

## 🔍 핵심 발견사항

### 1. 현재 시스템 구조
- **하드웨어**: AX630C NPU (3.2 TOPS @INT8)
- **메모리**: 4GB LPDDR4 (1GB 사용자용 + 3GB NPU 가속용)
- **스토리지**: 32GB eMMC
- **AI 프레임워크**: StackFlow (AXERA 자체 개발)
- **모델 형식**: .axmodel (AXERA 전용 형식)

### 2. 모델 변환 체인 분석

```
GGUF 모델 → ONNX → axmodel → M5Stack LLM Module
    ↓           ↓        ↓           ↓
llama.cpp   Pulsar2   StackFlow   실제 실행
 형식      툴체인    런타임      환경
```

## ✅ GGUF 모델 지원 가능성: **가능함 (단, 변환 과정 필요)**

### 3. 지원 가능한 이유

#### 3.1 AXERA 공식 지원 모델
AXERA-TECH GitHub 저장소에서 확인된 AX630C 지원 모델:
- **Qwen2.5** ✓
- **Qwen3** ✓ 
- **MiniCPM** ✓
- **SmolLM2** ✓
- **Llama3** ✓

#### 3.2 Pulsar2 툴체인 지원
- **입력 형식**: `.onnx`, `.safetensor`, `pytorch_model.bin`
- **출력 형식**: `.axmodel` (AX630C 네이티브 형식)
- **명령어 예시**:
```bash
pulsar2 llm_build --input_path model/ --output_path output/ --chip AX630C
```

#### 3.3 변환 경로 확인
1. **GGUF → ONNX**: llama.cpp 생태계 도구 사용
2. **ONNX → axmodel**: Pulsar2 툴체인 사용
3. **배포**: M5Stack LLM Module의 eMMC에 모델 설치

## 🛠️ 구현 방법

### 4. GGUF 모델 사용을 위한 단계

#### 4.1 필요 도구 설치
```bash
# 1. llama.cpp 설치 (GGUF → ONNX 변환용)
git clone https://github.com/ggerganov/llama.cpp.git

# 2. Pulsar2 툴체인 설치 (ONNX → axmodel 변환용)
git clone https://github.com/AXERA-TECH/ax-llm-build.git
```

#### 4.2 모델 변환 프로세스
```bash
# 1단계: GGUF 모델을 ONNX로 변환
python convert-hf-to-gguf.py model/ --outfile model.gguf
python convert-gguf-to-onnx.py model.gguf --output model.onnx

# 2단계: ONNX를 axmodel로 변환
pulsar2 llm_build \
    --input_path model.onnx \
    --output_path model.axmodel \
    --chip AX630C \
    --kv_cache_len 1023 \
    --hidden_state_type bf16 \
    --prefill_len 128
```

#### 4.3 M5Stack LLM Module 설정 변경
```cpp
// Arduino 코드에서 모델명 변경
ApiLlmSetupConfig_t config;
config.model = "custom-model-name";  // 새 모델명으로 변경
config.prompt = "You are a helpful AI assistant.";
config.max_token_len = 150;
```

## ⚠️ 제약사항 및 고려사항

### 5. 기술적 제약사항

#### 5.1 하드웨어 제약
- **메모리 한계**: 사용자 영역 1GB (모델 크기 제한)
- **권장 모델 크기**: 최대 1.5B 파라미터
- **정량화 요구**: INT8 양자화 필수 (성능 최적화)

#### 5.2 호환성 제약
- **지원 아키텍처**: Transformer 기반 모델만 지원
- **검증된 모델**: Qwen, Llama, MiniCPM 계열
- **실험적 지원**: 기타 모델은 추가 테스트 필요

#### 5.3 개발 환경 요구
- **Linux 환경**: Pulsar2 툴체인은 Linux에서 동작
- **Docker 지원**: 공식 Docker 이미지 제공
- **전문 지식**: ONNX, 양자화, NPU 최적화 지식 필요

## 🎯 권장 실행 계획

### 6. 단계별 실행 방안

#### 6.1 1단계: 환경 구축 (1-2주)
- [ ] Linux 개발 환경 준비
- [ ] Pulsar2 툴체인 설치 및 검증
- [ ] 기본 변환 파이프라인 구축

#### 6.2 2단계: 기본 모델 테스트 (1주)
- [ ] 검증된 모델(Llama3-1B 등) GGUF 버전 확보
- [ ] GGUF → axmodel 변환 테스트
- [ ] M5Stack에서 동작 검증

#### 6.3 3단계: 커스텀 모델 적용 (2-3주)
- [ ] 원하는 GGUF 모델 선정
- [ ] 변환 및 최적화
- [ ] 성능 튜닝 및 메모리 최적화

## 📚 참고 자료

### 7. 기술 문서 및 리소스

#### 7.1 공식 문서
- [AXERA Pulsar2 Documentation](https://pulsar2-docs.readthedocs.io/)
- [M5Stack LLM Module 사양서](https://docs.m5stack.com/en/module/llm)
- [AX630C 프로세서 매뉴얼](https://www.axera-tech.com/product/T130002.html)

#### 7.2 GitHub 저장소
- [AXERA-TECH/ax-llm](https://github.com/AXERA-TECH/ax-llm)
- [AXERA-TECH/pulsar2-docs](https://github.com/AXERA-TECH/pulsar2-docs-en)
- [ggerganov/llama.cpp](https://github.com/ggerganov/llama.cpp)

#### 7.3 변환 도구
- [llama.cpp GGUF 변환 도구](https://github.com/ggerganov/llama.cpp/discussions/2948)
- [Pulsar2 LLM Build Guide](https://pulsar2-docs.readthedocs.io/en/latest/appendix/build_llm.html)

## 🏁 결론

**M5Stack LLM Module에서 GGUF 모델 사용은 기술적으로 가능하나, 다음과 같은 과정이 필요합니다:**

1. **변환 과정 필수**: GGUF → ONNX → axmodel 변환 체인
2. **제약사항 준수**: 1.5B 파라미터 이하, INT8 양자화
3. **개발 환경**: Linux 기반 Pulsar2 툴체인 환경 구축
4. **전문성 요구**: NPU 최적화 및 모델 변환 지식

**권장사항**: 먼저 검증된 모델(Llama3-1B)로 변환 프로세스를 확립한 후, 원하는 GGUF 모델을 단계적으로 적용하는 것을 권장합니다.

---

**작성일**: 2025-01-12  
**조사자**: AI 개발팀  
**문서 버전**: 1.0
