# Android BLE 앱 빌드 가이드

## 📱 개요

본 문서는 M5Stack Core3 (ESP32-S3)와 BLE로 통신하는 Android 애플리케이션의 빌드 및 배포 과정에 대해 설명합니다. 이 앱은 Jetpack Compose를 사용하여 구현되었으며, BLE 프로토콜을 통해 M5Stack의 LLM 모듈과 통신합니다.

## ✅ 필수 요구사항

### 1. 소프트웨어 요구사항
- **Android Studio**: Hedgehog (2023.1.1) 이상
- **JDK**: 11 이상
- **Gradle**: 8.2 이상
- **Kotlin**: 1.9.20 이상

### 2. 하드웨어 요구사항
- Android 5.0 (API 레벨 21) 이상이 실행되는 장치
- BLE (Bluetooth Low Energy) 지원 하드웨어
- USB 케이블 (디버그용)

## 🚀 빌드 단계

### 1. 프로젝트 설정

#### 1.1 소스 코드 가져오기
```bash
# 프로젝트 루트 디렉토리로 이동
cd /home/siusiu/PlatformIO1

# Android 앱 디렉토리 확인
ls -la android-app
```

#### 1.2 Gradle Wrapper 설정
```bash
# 만약 Gradle Wrapper가 없다면 생성
cd android-app
touch gradle/wrapper/gradle-wrapper.properties
chmod +x gradlew

# Gradle Wrapper JAR 다운로드
mkdir -p gradle/wrapper
wget -O gradle/wrapper/gradle-wrapper.jar https://github.com/gradle/gradle/raw/v8.2.0/gradle/wrapper/gradle-wrapper.jar

# Gradle Wrapper 속성 설정
cat > gradle/wrapper/gradle-wrapper.properties << EOF
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-8.2-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
EOF
```

#### 1.3 local.properties 설정
```bash
# Android SDK 경로 설정 (환경에 맞게 조정)
echo "sdk.dir=/home/siusiu/Android/Sdk" > local.properties
```

### 2. 빌드 프로세스

#### 2.1 Debug 빌드
```bash
# Debug APK 빌드
./gradlew assembleDebug

# 빌드 결과 확인
ls -la app/build/outputs/apk/debug/
```

#### 2.2 Release 빌드
```bash
# Release 빌드 (서명 설정 필요)
./gradlew assembleRelease

# 빌드 결과 확인
ls -la app/build/outputs/apk/release/
```

#### 2.3 Bundle 빌드 (Play Store 배포용)
```bash
# 앱 번들 빌드
./gradlew bundleRelease

# 빌드 결과 확인
ls -la app/build/outputs/bundle/release/
```

### 3. APK 서명

#### 3.1 키스토어 생성
```bash
# 키스토어가 없는 경우 생성
keytool -genkey -v -keystore m5stack-app.keystore -alias m5stack -keyalg RSA -keysize 2048 -validity 10000
```

#### 3.2 앱 서명 설정
`app/build.gradle.kts` 파일에 다음 내용 추가:
```kotlin
android {
    // 기존 설정...
    
    signingConfigs {
        create("release") {
            storeFile = file("../m5stack-app.keystore")
            storePassword = "your-store-password"
            keyAlias = "m5stack"
            keyPassword = "your-key-password"
        }
    }
    
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

#### 3.3 수동 APK 서명
```bash
# APK 서명
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore m5stack-app.keystore app/build/outputs/apk/release/app-release-unsigned.apk m5stack

# 정렬 및 최적화
zipalign -v 4 app/build/outputs/apk/release/app-release-unsigned.apk app-release.apk
```

### 4. 설치 및 테스트

#### 4.1 USB 설치
```bash
# 연결된 장치 확인
adb devices

# APK 설치
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 앱 시작
adb shell am start -n com.example.m5stackble/.MainActivity
```

#### 4.2 Over-the-Air 설치
```bash
# 설치 가능한 APK 서버에 업로드
scp app-release.apk user@your-server:/var/www/html/apps/

# QR 코드 생성 (선택사항)
qrencode -o m5stack-app-qr.png "https://your-server.com/apps/app-release.apk"
```

### 5. CI/CD 통합

#### 5.1 GitHub Actions 워크플로우
`.github/workflows/android-build.yml`:
```yaml
name: Android Build

on:
  push:
    branches: [ main, develop ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    
    - name: Set up JDK 11
      uses: actions/setup-java@v3
      with:
        java-version: '11'
        distribution: 'temurin'
        
    - name: Grant execute permission for gradlew
      run: chmod +x gradlew
      working-directory: android-app
      
    - name: Build Debug APK
      run: ./gradlew assembleDebug
      working-directory: android-app
      
    - name: Upload Debug APK
      uses: actions/upload-artifact@v3
      with:
        name: app-debug
        path: android-app/app/build/outputs/apk/debug/app-debug.apk
```

#### 5.2 Jenkins 파이프라인
```groovy
pipeline {
    agent { label 'android' }
    
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        
        stage('Build') {
            steps {
                dir('android-app') {
                    sh 'chmod +x ./gradlew'
                    sh './gradlew clean assembleDebug'
                }
            }
        }
        
        stage('Test') {
            steps {
                dir('android-app') {
                    sh './gradlew test'
                }
            }
        }
        
        stage('Archive') {
            steps {
                archiveArtifacts artifacts: 'android-app/app/build/outputs/apk/debug/app-debug.apk', fingerprint: true
            }
        }
    }
    
    post {
        success {
            echo 'Build completed successfully!'
        }
        failure {
            echo 'Build failed!'
        }
    }
}
```

## 📦 앱 최적화

### 1. APK 크기 최적화
```gradle
android {
    // 이미지 최적화
    buildTypes {
        release {
            shrinkResources true
            minifyEnabled true
            proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
        }
    }
    
    // ABI 분할
    splits {
        abi {
            enable true
            reset()
            include 'x86', 'x86_64', 'armeabi-v7a', 'arm64-v8a'
            universalApk false
        }
    }
}
```

### 2. R8/ProGuard 설정
`proguard-rules.pro`:
```
# Bluetooth 클래스 보존
-keep class android.bluetooth.** { *; }
-keep class com.example.m5stackble.BLEManager { *; }

# Kotlin 시리얼라이제이션 보존
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
```

## 🔄 버전 관리

### 1. 버전 설정
`app/build.gradle.kts`:
```kotlin
android {
    defaultConfig {
        applicationId = "com.example.m5stackble"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }
}
```

### 2. 자동 버전 증가 스크립트
```groovy
// 빌드 전 버전 코드 자동 증가
def incrementVersionCode() {
    def versionPropsFile = file('version.properties')
    
    if (versionPropsFile.canRead()) {
        def Properties versionProps = new Properties()
        versionProps.load(new FileInputStream(versionPropsFile))
        
        def versionCode = versionProps['VERSION_CODE'].toInteger() + 1
        versionProps['VERSION_CODE'] = versionCode.toString()
        versionProps.store(versionPropsFile.newWriter(), null)
        
        return versionCode
    } else {
        throw new GradleException("Could not read version.properties!")
    }
}
```

## 🧪 테스트 빌드

### 1. 테스트 설정
```kotlin
android {
    testOptions {
        unitTests {
            includeAndroidResources = true
            returnDefaultValues = true
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("androidx.test.ext:junit:1.1.5")
    testImplementation("org.mockito:mockito-core:5.3.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
```

### 2. 테스트 실행
```bash
# 단위 테스트 실행
./gradlew test

# 계측 테스트 실행 (연결된 장치 필요)
./gradlew connectedAndroidTest
```

## 📋 빌드 체크리스트

### 1. 릴리즈 전 확인 사항
- [ ] 앱 버전 코드/이름 업데이트
- [ ] 모든 테스트 통과 확인
- [ ] ProGuard 규칙 확인
- [ ] 서명 키 설정 확인
- [ ] 매니페스트의 권한 설정 검증
- [ ] 최소 SDK 버전 확인
- [ ] 리소스 최적화 확인
- [ ] 릴리즈 노트 작성

### 2. 빌드 검증
- [ ] APK 설치 테스트
- [ ] 기본 기능 테스트
- [ ] BLE 연결 테스트
- [ ] 다양한 화면 크기 테스트
- [ ] 배터리 사용량 확인

## 🔍 문제 해결

### 1. 일반적인 빌드 문제

#### Gradle 동기화 실패
```bash
# Gradle 캐시 삭제
./gradlew clean
rm -rf .gradle
```

#### SDK 버전 오류
```
# local.properties 확인
cat local.properties

# 환경 변수 설정
export ANDROID_HOME=/path/to/android/sdk
```

### 2. 서명 관련 문제

#### 키스토어 오류
```bash
# 키스토어 정보 확인
keytool -list -v -keystore m5stack-app.keystore
```

#### 서명 검증
```bash
# APK 서명 검증
jarsigner -verify -verbose -certs app-release.apk
```

---

**문서 버전**: 1.0  
**작성일**: 2025-10-13  
**작성자**: M5Stack LLM Project Team
