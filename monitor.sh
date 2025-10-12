#!/bin/bash
# M5Stack Core3 시리얼 모니터 스크립트

PIO="$HOME/.platformio/penv/bin/pio"

echo "=========================================="
echo "M5Stack Core3 시리얼 모니터"
echo "=========================================="
echo ""
echo "종료하려면 Ctrl+C를 누르세요"
echo ""

$PIO device monitor --baud 115200 --filter time
