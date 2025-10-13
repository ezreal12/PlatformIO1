# M5Stack BLE Android App

## 프로젝트 개요
M5Stack Core3 (ESP32-S3)와 BLE로 통신하는 Android 앱입니다.

## 기능
- BLE 장치 스캔 (M5Stack-Core3 탐지)
- Nordic UART Service (NUS)를 통한 통신
- 실시간 메시지 송수신
- LLM 응답 표시

## 개발 환경
- Android Studio Hedgehog | 2023.1.1+
- Kotlin 1.9+
- Jetpack Compose
- minSdk 21 (Android 5.0+)
- targetSdk 34 (Android 14)

## 빌드 방법

### 1. Android Studio에서 프로젝트 열기
```bash
# Android Studio에서 File → Open 선택
# android-app 폴더 선택
```

### 2. Gradle 동기화
```bash
# Android Studio가 자동으로 Gradle 동기화 시작
# 완료될 때까지 대기
```

### 3. 앱 빌드 및 실행
```bash
# 안드로이드 기기 연결 또는 에뮬레이터 실행
# Run → Run 'app' (Shift+F10)
```

## 프로젝트 구조
```
android-app/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/m5stackble/
│   │   │   │   ├── BLEManager.kt         # BLE 통신 매니저
│   │   │   │   ├── MainActivity.kt       # 메인 액티비티
│   │   │   │   └── App.kt                # 앱 클래스
│   │   │   ├── AndroidManifest.xml       # 앱 매니페스트
│   │   │   └── res/                       # 리소스 파일
│   │   └── build.gradle                   # 앱 빌드 설정
│   └── build.gradle                       # 프로젝트 빌드 설정
└── settings.gradle                        # Gradle 설정
```

## 사용 방법

### 1. 앱 실행
1. M5Stack Core3의 전원을 켜고 BLE 펌웨어가 실행되는지 확인
2. Android 앱 실행
3. 권한 요청 시 모두 허용

### 2. 장치 연결
1. "BLE 스캔 시작" 버튼 클릭
2. "M5Stack-Core3" 장치 선택
3. 자동으로 연결 및 Service 탐색

### 3. 메시지 송수신
1. 메시지 입력 필드에 질문 입력
2. "전송" 버튼 클릭
3. M5Stack에서 LLM 응답 수신
4. 화면에 응답 표시

## 트러블슈팅

### 장치가 스캔되지 않음
- 위치 권한이 허용되었는지 확인
- Bluetooth가 켜져 있는지 확인
- M5Stack이 BLE Advertising 중인지 확인

### 연결 실패
- 다른 앱에서 이미 연결되어 있지 않은지 확인
- M5Stack을 재부팅 후 다시 시도
- 안드로이드 기기의 Bluetooth를 껐다 켜보기

### 메시지 수신 안됨
- Notification이 올바르게 설정되었는지 확인
- M5Stack 시리얼 모니터로 메시지 전송 확인

## 라이선스
MIT License

## 작성자
M5Stack LLM Project Team
