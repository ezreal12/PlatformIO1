# Android 앱 빌드 및 설치 가이드

## 📱 개요
M5Stack Core3와 BLE로 통신하는 Android 앱을 빌드하고 설치하는 방법입니다.

## ✅ 필수 요구사항

### 1. 소프트웨어
- **Android Studio**: Hedgehog (2023.1.1) 이상
- **JDK**: 11 이상
- **Android SDK**: API Level 21+ (Android 5.0 이상)
- **Kotlin**: 1.9.20 이상

### 2. 하드웨어
- Android 기기 (Android 5.0 이상, BLE 지원)
- USB 케이블 (디버깅용)

## 🚀 빌드 방법

### 방법 1: Android Studio 사용 (권장)

#### 1단계: 프로젝트 열기
```bash
# Android Studio 실행
# File → Open 선택
# android-app 폴더 선택
```

#### 2단계: Gradle 동기화
- Android Studio가 자동으로 Gradle 동기화를 시작합니다
- 하단의 "Build" 탭에서 진행 상황 확인
- 의존성 다운로드 완료까지 대기 (최초 1회만)

#### 3단계: 빌드
```
Build → Make Project (Ctrl+F9)
```

또는 APK 직접 생성:
```
Build → Build Bundle(s) / APK(s) → Build APK(s)
```

#### 4단계: 설치 및 실행
```
Run → Run 'app' (Shift+F10)
```

### 방법 2: 명령줄 사용

#### 1단계: 프로젝트 디렉토리로 이동
```bash
cd /home/siusiu/PlatformIO1/android-app
```

#### 2단계: Gradle Wrapper 권한 설정 (Linux/macOS)
```bash
chmod +x gradlew
```

#### 3단계: 빌드
```bash
# Debug APK 빌드
./gradlew assembleDebug

# Release APK 빌드 (서명 필요)
./gradlew assembleRelease
```

#### 4단계: APK 위치 확인
```
Debug APK: app/build/outputs/apk/debug/app-debug.apk
Release APK: app/build/outputs/apk/release/app-release.apk
```

## 📲 설치 방법

### 방법 1: Android Studio에서 직접 설치
1. Android 기기를 USB로 연결
2. 기기에서 "개발자 옵션" 활성화
3. "USB 디버깅" 허용
4. Android Studio에서 Run 버튼 클릭

### 방법 2: ADB 명령으로 설치
```bash
# ADB 설치 확인
adb version

# 연결된 기기 확인
adb devices

# APK 설치
adb install app/build/outputs/apk/debug/app-debug.apk

# 기존 앱 덮어쓰기 설치
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 방법 3: APK 파일 직접 전송
1. APK 파일을 Android 기기로 전송 (USB, 이메일, 클라우드 등)
2. 기기에서 "출처를 알 수 없는 앱 설치" 허용
3. APK 파일 클릭하여 설치

## 🔧 개발자 옵션 활성화

### Android 기기 설정:
1. **설정** → **휴대전화 정보** (또는 **기기 정보**)
2. **빌드 번호**를 7번 연속 탭
3. "개발자가 되었습니다!" 메시지 확인
4. **설정** → **개발자 옵션** → **USB 디버깅** 활성화

## 🔐 권한 설정

앱 실행 시 다음 권한이 필요합니다:

### Android 12+ (API 31+)
- `BLUETOOTH_SCAN`
- `BLUETOOTH_CONNECT`
- `ACCESS_FINE_LOCATION`

### Android 11 이하
- `BLUETOOTH`
- `BLUETOOTH_ADMIN`
- `ACCESS_FINE_LOCATION`

앱 최초 실행 시 자동으로 권한 요청 팝업이 표시됩니다.

## 🐛 트러블슈팅

### 문제 1: Gradle 동기화 실패
```bash
# Gradle 캐시 삭제
./gradlew clean

# Android Studio: File → Invalidate Caches → Invalidate and Restart
```

### 문제 2: SDK 버전 오류
```
# SDK Manager 열기 (Android Studio)
Tools → SDK Manager

# 필요한 SDK 설치
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0
```

### 문제 3: ADB 인식 실패
```bash
# ADB 서버 재시작
adb kill-server
adb start-server

# USB 디버깅 재설정
# 기기에서 USB 디버깅 해제 → 재활성화
```

### 문제 4: 앱 설치 실패 (INSTALL_FAILED_UPDATE_INCOMPATIBLE)
```bash
# 기존 앱 완전 삭제 후 재설치
adb uninstall com.example.m5stackble
adb install app/build/outputs/apk/debug/app-debug.apk
```

## 📊 빌드 구성

### Debug 빌드 (개발용)
- 디버깅 정보 포함
- 코드 난독화 없음
- 빠른 빌드 시간

### Release 빌드 (배포용)
- 코드 최적화
- ProGuard/R8 난독화
- APK 서명 필요

## 🔑 서명 키 생성 (Release 빌드용)

```bash
# 키스토어 생성
keytool -genkey -v -keystore my-release-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias my-key-alias

# app/build.gradle.kts에 서명 설정 추가
android {
    signingConfigs {
        release {
            storeFile = file("my-release-key.jks")
            storePassword = "password"
            keyAlias = "my-key-alias"
            keyPassword = "password"
        }
    }
}
```

## 📝 빌드 로그 확인

### Android Studio
```
View → Tool Windows → Build
```

### 명령줄
```bash
# 상세 로그와 함께 빌드
./gradlew assembleDebug --info

# 전체 스택 트레이스
./gradlew assembleDebug --stacktrace
```

## 🎯 다음 단계

1. ✅ 앱 빌드 및 설치 완료
2. 📱 M5Stack Core3 BLE 펌웨어 업로드
3. 🔗 앱에서 M5Stack 연결
4. 💬 메시지 송수신 테스트
5. 🤖 LLM 응답 확인

## 📚 참고 자료

- [Android Developer Guide](https://developer.android.com/guide)
- [Kotlin Documentation](https://kotlinlang.org/docs/home.html)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [BLE Guide](https://developer.android.com/guide/topics/connectivity/bluetooth/ble-overview)

---

**문서 버전**: 1.0  
**작성일**: 2025-01-12  
**작성자**: M5Stack LLM Project Team
