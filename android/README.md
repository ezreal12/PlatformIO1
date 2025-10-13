# M5Stack Core3 LLM Assistant - Android App

## 개요

이 안드로이드 애플리케이션은 M5Stack Core3와 블루투스 연결하여 LLM의 응답을 실시간으로 수신합니다.

## 기능

- ✅ 블루투스 클래식을 통한 M5Stack Core3 연결
- ✅ 실시간 메시지 수신
- ✅ 메시지 전송 기능
- ✅ 연결 상태 표시
- ✅ 메시지 로그 표시

## 빌드 방법

### 사전 요구사항

- Android Studio Arctic Fox 이상
- JDK 11 이상
- Android SDK API 26 이상

### 빌드 단계

1. **Android Studio에서 프로젝트 열기**
   ```bash
   cd /home/siusiu/PlatformIO1/android
   # Android Studio에서 이 디렉토리를 열기
   ```

2. **Gradle 동기화**
   - Android Studio에서 자동으로 Gradle 동기화가 시작됩니다
   - 필요한 의존성이 다운로드됩니다

3. **빌드**
   - 메뉴: `Build > Make Project`
   - 또는 터미널에서: `./gradlew build`

4. **APK 생성**
   - 메뉴: `Build > Build Bundle(s) / APK(s) > Build APK(s)`
   - 또는 터미널에서: `./gradlew assembleDebug`

## 설치 방법

### Android Studio를 통한 설치

1. 안드로이드 스마트폰의 USB 디버깅 활성화
   - 설정 > 개발자 옵션 > USB 디버깅 ON

2. USB 케이블로 스마트폰 연결

3. Android Studio에서 실행
   - 상단의 Run 버튼 클릭 (녹색 삼각형)
   - 또는 Shift+F10

### 명령줄을 통한 설치

```bash
cd /home/siusiu/PlatformIO1/android

# 디버그 APK 빌드
./gradlew assembleDebug

# 설치
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 사용 방법

1. **블루투스 페어링**
   - 스마트폰 설정에서 M5Stack Core3와 먼저 페어링 필요
   - 설정 > 블루투스 > 새 기기 페어링
   - "M5Stack-Core3" 선택

2. **앱에서 연결**
   - 앱 실행
   - "연결" 버튼 클릭
   - 페어링된 장치 목록에서 M5Stack 선택

3. **메시지 수신**
   - 연결되면 M5Stack에서 전송하는 메시지가 자동으로 표시됩니다

## 코드 구조

```
android/
├── app/
│   ├── src/main/
│   │   ├── java/com/m5stack/llmassistant/
│   │   │   ├── MainActivity.kt          # 메인 액티비티
│   │   │   └── BluetoothManager.kt      # 블루투스 통신 관리
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   └── activity_main.xml    # UI 레이아웃
│   │   │   └── values/
│   │   │       ├── strings.xml
│   │   │       ├── colors.xml
│   │   │       └── themes.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## 주요 클래스

### BluetoothManager
블루투스 연결 및 통신을 관리하는 핵심 클래스

**주요 메서드:**
- `connect(device)`: 블루투스 장치에 연결
- `disconnect()`: 연결 해제
- `sendMessage(message)`: 메시지 전송 (1줄 사용!)
- `setOnMessageReceived(listener)`: 수신 리스너 설정

**사용 예시:**
```kotlin
// 메시지 전송 (매우 간단!)
bluetoothManager.sendMessage("Hello M5Stack!")
```

### MainActivity
UI와 블루투스 매니저를 연결하는 메인 액티비티

## 권한

이 앱은 다음 권한이 필요합니다:
- `BLUETOOTH` / `BLUETOOTH_CONNECT`
- `BLUETOOTH_ADMIN` / `BLUETOOTH_SCAN`
- `ACCESS_FINE_LOCATION`

Android 12 이상에서는 런타임 권한 요청이 자동으로 처리됩니다.

## 문제 해결

### 연결이 안될 때
1. M5Stack Core3가 켜져 있는지 확인
2. 블루투스 페어링이 되어 있는지 확인
3. 앱 권한이 모두 허용되어 있는지 확인

### 메시지가 수신되지 않을 때
1. 연결 상태 확인
2. M5Stack에서 메시지를 전송하고 있는지 확인
3. 앱을 재시작해보기

## 라이센스

MIT License
