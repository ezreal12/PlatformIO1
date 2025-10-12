#!/bin/bash
# M5Stack Core3 업로드 스크립트

PIO="$HOME/.platformio/penv/bin/pio"

echo "=========================================="
echo "M5Stack Core3 + LLM Module 업로드"
echo "=========================================="
echo ""

# 연결된 장치 확인
echo "연결된 장치 확인 중..."
$PIO device list

echo ""
echo "프로젝트 빌드 중..."
$PIO run

if [ $? -eq 0 ]; then
    echo ""
    echo "빌드 성공! 업로드를 시작합니다..."
    echo ""
    
    # 업로드 (포트 자동 감지)
    $PIO run --target upload
    
    if [ $? -eq 0 ]; then
        echo ""
        echo "업로드 완료!"
        echo ""
        read -p "시리얼 모니터를 실행하시겠습니까? (y/n): " answer
        
        if [ "$answer" = "y" ] || [ "$answer" = "Y" ]; then
            echo "시리얼 모니터 실행 중... (종료: Ctrl+C)"
            $PIO device monitor
        fi
    else
        echo ""
        echo "업로드 실패!"
        echo ""
        echo "문제 해결 방법:"
        echo "1. M5Stack Core3가 USB로 연결되어 있는지 확인"
        echo "2. 장치가 /dev/ttyUSB0 또는 /dev/ttyACM0으로 인식되는지 확인"
        echo "3. USB 케이블이 데이터 전송을 지원하는지 확인"
        echo "4. sudo usermod -a -G dialout \$USER 명령으로 권한 추가 후 재로그인"
    fi
else
    echo ""
    echo "빌드 실패! 에러 메시지를 확인하세요."
fi
