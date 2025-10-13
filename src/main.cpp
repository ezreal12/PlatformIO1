/**
 * M5Stack Core3 Avatar Basic Test - Minimal Working Example
 * 
 * 목표: M5Stack-Avatar 라이브러리의 기본 동작 확인
 * 
 * 기반: 공식 예제 (https://github.com/stack-chan/m5stack-avatar)
 * 
 * 주의사항:
 * - v0.10.0에서 스택 크기 부족으로 재부팅 가능성 있음
 * - 최대한 단순하게 구현
 * 
 * @date 2025-01-13
 */

#include <M5Unified.h>
#include <Avatar.h>

using namespace m5avatar;

Avatar avatar;

void setup()
{
    // 시리얼 초기화 (간단히)
    Serial.begin(115200);
    delay(500);
    
    Serial.println("=== M5Stack Core3 Avatar Basic Test ===");
    
    // M5Stack 초기화
    Serial.println("[1] M5.begin()...");
    M5.begin();
    
    Serial.printf("Display: %dx%d\n", M5.Display.width(), M5.Display.height());
    Serial.printf("Free Heap: %d bytes\n", ESP.getFreeHeap());
    
    // Avatar 초기화 (공식 예제와 동일)
    Serial.println("[2] avatar.init()...");
    avatar.init(); // start drawing
    
    Serial.println("✅ Setup Complete!");
    Serial.println("Avatar should be visible on screen");
}

void loop()
{
    // 공식 예제처럼: Avatar는 별도 스레드에서 업데이트되므로
    // loop()에서는 아무것도 하지 않아도 됨
    
    // 버튼 테스트만 추가
    M5.update();
    
    if (M5.BtnA.wasPressed()) {
        Serial.println("[Button A] Happy!");
        avatar.setExpression(Expression::Happy);
    }
    
    if (M5.BtnB.wasPressed()) {
        Serial.println("[Button B] Sad!");
        avatar.setExpression(Expression::Sad);
    }
    
    if (M5.BtnC.wasPressed()) {
        Serial.println("[Button C] Neutral!");
        avatar.setExpression(Expression::Neutral);
    }
    
    // 메모리 상태 체크 (10초마다)
    static unsigned long lastMemCheck = 0;
    if (millis() - lastMemCheck > 10000) {
        Serial.printf("[MEM] Free Heap: %d bytes\n", ESP.getFreeHeap());
        lastMemCheck = millis();
    }
}
