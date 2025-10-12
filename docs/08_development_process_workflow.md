# 개발 프로세스 및 워크플로우 (Development Process & Workflow)

## 개요

본 문서는 M5Stack Core3 + LLM Module 프로젝트의 개발 프로세스, 협업 방법론, 그리고 릴리즈 관리 워크플로우를 정의합니다. 효율적이고 체계적인 개발을 위한 모든 단계와 절차를 포함합니다.

## 1. 개발 방법론

### 1.1 애자일 개발 프로세스

#### 스프린트 기반 개발
```
스프린트 길이: 2주
계획 회의: 매 스프린트 시작일
일일 스탠드업: 매일 오전 9시
회고 회의: 매 스프린트 종료일
```

#### 역할 정의
```
Product Owner: 제품 요구사항 정의 및 우선순위 결정
Scrum Master: 프로세스 관리 및 장애물 제거  
Tech Lead: 기술적 의사결정 및 아키텍처 설계
Developer: 기능 개발 및 테스트
QA Engineer: 품질 보증 및 테스트 자동화
```

### 1.2 개발 단계별 프로세스

#### Phase 1: 기획 및 설계
```mermaid
graph LR
    A[요구사항 수집] --> B[기술 검토]
    B --> C[아키텍처 설계]
    C --> D[API 설계]
    D --> E[프로토타입 개발]
    E --> F[설계 승인]
```

#### Phase 2: 개발 및 테스트
```mermaid
graph LR
    A[기능 개발] --> B[단위 테스트]
    B --> C[통합 테스트]
    C --> D[코드 리뷰]
    D --> E[QA 테스트]
    E --> F[배포 준비]
```

#### Phase 3: 배포 및 운영
```mermaid
graph LR
    A[스테이징 배포] --> B[최종 검증]
    B --> C[프로덕션 배포]
    C --> D[모니터링]
    D --> E[피드백 수집]
    E --> F[버그 수정]
```

## 2. Git 워크플로우

### 2.1 브랜치 전략 (Git Flow)

#### 브랜치 구조
```
main (production)           # 프로덕션 릴리즈
├── develop (integration)   # 개발 통합
├── feature/feature-name    # 기능 개발
├── release/v1.2.0         # 릴리즈 준비
├── hotfix/critical-bug    # 긴급 수정
└── docs/update-readme     # 문서 업데이트
```

#### 브랜치 명명 규칙
```bash
# 기능 브랜치
feature/voice-recognition
feature/llm-integration
feature/audio-processing

# 버그 수정
bugfix/memory-leak-fix
bugfix/connection-timeout

# 릴리즈 브랜치
release/v1.0.0
release/v1.1.0-beta

# 핫픽스
hotfix/security-patch
hotfix/critical-crash-fix

# 문서
docs/api-documentation
docs/user-guide-update
```

### 2.2 개발 워크플로우

#### 새 기능 개발 프로세스
```bash
# 1. develop 브랜치에서 최신 코드 가져오기
git checkout develop
git pull origin develop

# 2. 새 기능 브랜치 생성
git checkout -b feature/voice-assistant-ui

# 3. 개발 진행
# 코딩, 테스트, 커밋 반복

# 4. 정기적으로 develop과 동기화
git checkout develop
git pull origin develop
git checkout feature/voice-assistant-ui
git rebase develop

# 5. Pull Request 생성
git push origin feature/voice-assistant-ui
# GitHub/GitLab에서 PR 생성

# 6. 코드 리뷰 후 머지
# develop 브랜치로 머지 완료
```

### 2.3 커밋 메시지 컨벤션

#### 커밋 메시지 형식
```
<type>(<scope>): <subject>

<body>

<footer>
```

#### 타입 정의
```
feat: 새로운 기능 추가
fix: 버그 수정
docs: 문서 변경
style: 코드 스타일 변경 (포매팅, 세미콜론 등)
refactor: 코드 리팩토링
test: 테스트 추가 또는 수정
chore: 빌드 도구나 보조 도구 변경
perf: 성능 개선
```

#### 커밋 메시지 예시
```bash
feat(voice): Add wake word detection

- Implement KWS using M5Module-LLM API
- Add configurable wake word settings
- Include error handling for connection failures

Closes #123
```

```bash
fix(audio): Fix memory leak in audio buffer

The audio processing loop was not properly releasing
buffers, causing gradual memory consumption increase.

- Add proper buffer cleanup in destructor
- Implement RAII pattern for buffer management

Fixes #456
```

### 2.4 코드 리뷰 프로세스

#### Pull Request 템플릿
```markdown
## 변경 사항 요약
- [ ] 새 기능 추가
- [ ] 버그 수정  
- [ ] 성능 개선
- [ ] 리팩토링
- [ ] 문서 업데이트

## 상세 설명
이 PR은...

## 테스트 완료 항목
- [ ] 단위 테스트 통과
- [ ] 통합 테스트 통과
- [ ] 하드웨어 테스트 완료
- [ ] 메모리 누수 검사 완료

## 체크리스트
- [ ] 코딩 컨벤션 준수
- [ ] 문서 업데이트 완료
- [ ] 브레이킹 체인지 확인
- [ ] 성능 영향도 검토

## 리뷰어
@tech-lead @senior-developer
```

#### 리뷰 기준
```
필수 검토 항목:
1. 기능 요구사항 충족
2. 코딩 컨벤션 준수
3. 테스트 커버리지
4. 성능 영향도
5. 보안 고려사항
6. 문서화 완성도

승인 조건:
- 최소 2명의 리뷰어 승인
- 모든 자동 테스트 통과
- CI/CD 파이프라인 성공
```

## 3. 이슈 관리 및 프로젝트 추적

### 3.1 이슈 분류 시스템

#### 이슈 타입
```
📋 Epic: 대규모 기능 개발
🚀 Feature: 새로운 기능
🐛 Bug: 버그 보고
📚 Documentation: 문서 관련
🔧 Enhancement: 기존 기능 개선
❓ Question: 질문 및 토론
```

#### 우선순위 라벨
```
🔴 Critical: 시스템 크래시, 보안 이슈
🟠 High: 주요 기능 버그
🟡 Medium: 일반적인 개선사항
🟢 Low: 사소한 버그, 문서 수정
```

#### 상태 라벨
```
📝 Todo: 작업 대기
🔄 In Progress: 작업 진행 중
👀 In Review: 리뷰 대기
✅ Done: 작업 완료
🚫 Blocked: 작업 차단됨
```

### 3.2 이슈 템플릿

#### 버그 리포트 템플릿
```markdown
## 버그 설명
간단명료한 버그 설명

## 재현 단계
1. 이동: '...'
2. 클릭: '....'
3. 스크롤: '....'
4. 확인: 오류 발생

## 예상 동작
정상적으로 동작해야 하는 방식

## 실제 동작
실제로 발생한 문제

## 환경 정보
- 하드웨어: M5Stack Core3 
- 펌웨어 버전: v1.2.0
- 빌드 환경: PlatformIO 6.1.0
- 운영체제: Ubuntu 20.04

## 추가 정보
로그 파일, 스크린샷 등
```

#### 기능 요청 템플릿
```markdown
## 기능 설명
요청하는 기능에 대한 명확한 설명

## 문제/필요성
이 기능이 필요한 이유

## 제안된 해결책
원하는 구현 방식

## 대안
고려해본 다른 방법들

## 추가 컨텍스트
관련 자료, 참고 링크 등
```

### 3.3 프로젝트 보드 운영

#### 칸반 보드 구성
```
Backlog     | Ready      | In Progress | Review     | Testing    | Done
------------|------------|-------------|------------|------------|--------
새로운      | 작업 준비   | 개발 중     | 코드 리뷰   | QA 테스트  | 완료
아이디어    | 완료된     | 담당자     | 진행 중    | 진행 중    | 항목들
대기 중     | 이슈들     | 배정됨     |            |            |
```

#### 스프린트 계획
```markdown
## Sprint 12 (2025-03-01 ~ 2025-03-14)

### 스프린트 목표
음성 인식 성능 향상 및 다국어 지원 추가

### 계획된 작업
- [ ] #234 KWS 정확도 개선
- [ ] #235 한국어 ASR 모델 통합  
- [ ] #236 응답 지연시간 최적화
- [ ] #237 배터리 수명 개선

### 스프린트 메트릭
- Velocity: 32 Story Points
- 팀 Capacity: 80 시간
- 예상 완료율: 95%
```

## 4. 품질 보증 프로세스

### 4.1 코드 품질 관리

#### 자동화된 품질 검사
```yaml
# .github/workflows/quality-check.yml
name: Code Quality Check

on: [push, pull_request]

jobs:
  code-quality:
    runs-on: ubuntu-latest
    steps:
      - name: Checkout code
        uses: actions/checkout@v3
        
      - name: Static Analysis
        run: |
          # 정적 분석 도구 실행
          cppcheck --enable=all src/
          
      - name: Code Formatting Check
        run: |
          # 코드 포매팅 검사
          clang-format --dry-run --Werror src/**/*.cpp
          
      - name: Documentation Check
        run: |
          # 문서 링크 검사
          markdown-link-check docs/*.md
```

#### 코드 메트릭 추적
```cpp
// 복잡도 측정 기준
- Cyclomatic Complexity: 최대 10
- Function Length: 최대 50줄
- Class Size: 최대 500줄
- File Size: 최대 1000줄

// 테스트 커버리지 목표
- 단위 테스트: 80% 이상
- 통합 테스트: 70% 이상
- 전체 커버리지: 75% 이상
```

### 4.2 테스트 자동화

#### CI/CD 테스트 파이프라인
```yaml
# .github/workflows/test-pipeline.yml
name: Test Pipeline

on:
  push:
    branches: [develop, main]
  pull_request:
    branches: [main]

jobs:
  unit-tests:
    runs-on: ubuntu-latest
    steps:
      - name: Run Unit Tests
        run: pio test --environment native
        
  integration-tests:
    runs-on: ubuntu-latest
    needs: unit-tests
    steps:
      - name: Hardware Simulation Tests
        run: pio test --environment simulation
        
  hardware-tests:
    runs-on: self-hosted
    needs: integration-tests
    if: github.ref == 'refs/heads/main'
    steps:
      - name: Deploy to Test Hardware
        run: |
          pio run --target upload --environment test-device
          ./scripts/run-hardware-tests.sh
```

### 4.3 성능 모니터링

#### 성능 벤치마크
```cpp
// performance_monitor.h
class PerformanceMonitor {
public:
    struct Metrics {
        unsigned long responseTime;    // LLM 응답 시간 (ms)
        size_t memoryUsage;           // 메모리 사용량 (bytes)
        float cpuUsage;               // CPU 사용률 (%)
        int batteryLevel;             // 배터리 레벨 (%)
    };
    
    void recordMetrics();
    void reportDailyStats();
    bool checkPerformanceThresholds();
};

// 성능 기준값
const unsigned long MAX_RESPONSE_TIME = 3000;  // 3초
const size_t MAX_MEMORY_USAGE = 200000;        // 200KB
const float MAX_CPU_USAGE = 80.0f;             // 80%
```

## 5. 릴리즈 관리

### 5.1 릴리즈 계획

#### 릴리즈 일정
```
Major Release (x.0.0): 분기별 (3개월)
Minor Release (x.y.0): 월별
Patch Release (x.y.z): 필요시 (버그 수정)
Hotfix Release: 즉시 (치명적 버그)
```

#### 릴리즈 브랜치 전략
```bash
# 릴리즈 브랜치 생성
git checkout develop
git checkout -b release/v1.2.0

# 릴리즈 준비 작업
./scripts/prepare-release.sh v1.2.0

# 최종 테스트 및 버그 수정
# 릴리즈 노트 작성
# 문서 업데이트

# main으로 머지
git checkout main
git merge release/v1.2.0
git tag v1.2.0

# develop으로 백머지
git checkout develop  
git merge main
```

### 5.2 릴리즈 체크리스트

#### Pre-Release 체크리스트
```markdown
## 릴리즈 v1.2.0 체크리스트

### 개발 완료 확인
- [ ] 모든 계획된 기능 구현 완료
- [ ] 알려진 버그 수정 완료
- [ ] 코드 리뷰 완료
- [ ] 단위 테스트 통과 (>80% 커버리지)
- [ ] 통합 테스트 통과

### 품질 검증
- [ ] 하드웨어 테스트 완료
- [ ] 성능 벤치마크 통과
- [ ] 메모리 누수 검사 완료
- [ ] 보안 취약점 검사 완료

### 문서화
- [ ] API 문서 업데이트
- [ ] 사용자 가이드 업데이트  
- [ ] 릴리즈 노트 작성
- [ ] CHANGELOG.md 업데이트

### 배포 준비
- [ ] 빌드 검증 (모든 환경)
- [ ] 스테이징 배포 테스트
- [ ] 백업 및 롤백 절차 확인
- [ ] 모니터링 대시보드 준비
```

### 5.3 릴리즈 노트 템플릿

```markdown
# Release v1.2.0 - "Enhanced Voice Recognition"

Released: 2025-03-15

## 🚀 새로운 기능
- **다국어 음성 인식**: 한국어, 영어, 일본어 지원
- **향상된 KWS**: 웨이크워드 인식률 25% 개선
- **배터리 최적화**: 대기 모드에서 40% 전력 절약

## 🐛 버그 수정
- 메모리 누수로 인한 시스템 불안정성 해결
- LLM 응답 지연 문제 수정
- 오디오 버퍼 오버플로우 이슈 해결

## 🔄 개선사항
- 응답 시간 30% 단축
- 음성 인식 정확도 15% 향상
- 사용자 인터페이스 개선

## 📋 기술적 변경사항
- M5Module-LLM 라이브러리 v1.1.0으로 업그레이드
- 새로운 오디오 처리 알고리즘 적용
- 메모리 관리 최적화

## 🚨 중요 변경사항 (Breaking Changes)
- 구 버전 설정 파일 호환성 없음
- API 시그니처 변경: `VoiceAssistant::setup()` 매개변수 추가

## 📖 문서 업데이트
- [새로운 API 문서](./docs/03_module_function_specification.md)
- [마이그레이션 가이드](./docs/migration_v1.2.0.md)

## ⬆️ 업그레이드 방법
1. 기존 설정 백업: `cp config.json config.json.bak`
2. 새 펌웨어 플래시: `pio run --target upload`
3. 설정 파일 업데이트 (가이드 참조)

## 🔗 다운로드
- [펌웨어 바이너리](./releases/v1.2.0/firmware.bin)
- [소스 코드](https://github.com/project/releases/tag/v1.2.0)

## 🙏 기여해주신 분들
- @developer1 - 다국어 지원 구현
- @developer2 - 성능 최적화
- @tester1 - 품질 보증
```

## 6. 협업 도구 및 커뮤니케이션

### 6.1 개발 도구 스택

#### 필수 도구
```
IDE/Editor: Visual Studio Code + PlatformIO
Version Control: Git + GitHub
Project Management: GitHub Projects / Jira
Communication: Slack / Discord
Documentation: Markdown + GitHub Wiki
CI/CD: GitHub Actions
Monitoring: Custom Dashboard
```

#### 권장 VS Code 확장
```
필수 확장:
- PlatformIO IDE
- C/C++
- GitLens
- Better Comments
- Markdown All in One

권장 확장:
- Todo Tree
- Error Lens
- Code Spell Checker
- Arduino
```

### 6.2 커뮤니케이션 프로토콜

#### 일일 스탠드업 형식
```
어제 완료한 작업:
- 기능 X 개발 완료
- 버그 Y 수정

오늘 계획된 작업:  
- 기능 Z 테스트
- 문서 업데이트

장애물/도움 요청:
- 하드웨어 이슈로 테스트 지연
- 라이브러리 호환성 문제
```

#### 회의 템플릿
```markdown
## 스프린트 계획 회의

**일시**: 2025-03-01 10:00
**참석자**: @team-members
**안건**: 스프린트 12 계획

### 스프린트 목표 설정
1. 음성 인식 성능 향상
2. 다국어 지원 추가
3. 배터리 수명 개선

### 백로그 우선순위 결정
- High: #234, #235, #236
- Medium: #237, #238
- Low: #239, #240

### 작업 분배
- @dev1: KWS 개선 (#234)
- @dev2: 다국어 지원 (#235)
- @dev3: 성능 최적화 (#236)

### 액션 아이템
- [ ] 하드웨어 테스트 환경 구축 (@dev1)
- [ ] 성능 벤치마크 도구 개발 (@dev2)
- [ ] 문서 업데이트 계획 수립 (@tech-writer)

**다음 회의**: 2025-03-15 10:00 (회고)
```

## 7. 모니터링 및 피드백

### 7.1 개발 메트릭 추적

#### 팀 생산성 지표
```
개발 속도 (Velocity): Story Point/Sprint
코드 품질: Bug/Feature 비율
배포 빈도: Release/Month  
변경 실패율: Failed Deploy %
복구 시간: MTTR (Mean Time To Recovery)
```

#### 코드 품질 지표
```cpp
// 메트릭 수집 스크립트
#!/bin/bash
echo "=== 개발 메트릭 리포트 ==="
echo "날짜: $(date)"
echo ""

# 코드 라인 수
echo "코드 라인 수:"
find src/ -name "*.cpp" -o -name "*.h" | xargs wc -l

# 커밋 통계
echo ""
echo "지난 주 커밋 통계:"
git log --since="1 week ago" --pretty=format:"%an" | sort | uniq -c

# 테스트 커버리지
echo ""
echo "테스트 커버리지:"
pio test --environment coverage
lcov --summary coverage.info
```

### 7.2 지속적 개선

#### 회고 회의 템플릿
```markdown
## 스프린트 12 회고

### 잘된 점 (Keep)
- 일일 스탠드업으로 소통 개선
- 자동화된 테스트로 품질 향상  
- 코드 리뷰 프로세스 정착

### 문제점 (Problem)
- 하드웨어 테스트 환경 부족
- 문서 업데이트 지연
- 성능 테스트 자동화 부재

### 개선 방안 (Try)
- 전용 테스트 하드웨어 구매
- 문서 자동 생성 도구 도입
- 성능 회귀 테스트 추가

### 액션 플랜
1. [ ] 테스트 하드웨어 예산 승인 요청
2. [ ] 문서 자동화 도구 조사 및 도입
3. [ ] 성능 테스트 자동화 개발 시작
```

---

**문서 버전**: 1.0  
**최종 수정**: 2025-10-12  
**작성자**: 개발팀

## 프로젝트 문서 완성

모든 요청된 문서가 성공적으로 작성되었습니다:

1. ✅ **아키텍처 명세** - 시스템 구조와 하드웨어/소프트웨어 아키텍처
2. ✅ **개발 환경 구축 가이드** - PlatformIO 설정부터 하드웨어 연결까지
3. ✅ **모듈/기능 명세서** - M5Unified와 M5Module-LLM API 상세 가이드
4. ✅ **비즈니스 로직/도메인 지식** - 음성 어시스턴트 워크플로우와 AI 도메인
5. ✅ **배포 및 빌드 가이드** - CI/CD부터 프로덕션 배포까지
6. ✅ **테스트 가이드** - 단위/통합/성능 테스트 전략
7. ✅ **코딩 컨벤션** - C++ 스타일 가이드와 임베디드 최적화
8. ✅ **개발 프로세스 및 워크플로우** - Git 워크플로우와 협업 프로세스

각 문서는 웹 조사를 통해 최신 정보를 반영하고, 프로젝트의 특성에 맞게 실용적인 가이드라인을 제공합니다.
