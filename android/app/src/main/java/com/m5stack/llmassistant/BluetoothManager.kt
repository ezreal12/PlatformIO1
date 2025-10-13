package com.m5stack.llmassistant

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.*
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.*

/**
 * M5Stack Core3 블루투스 통신 관리 클래스
 * 
 * 이 클래스는 ESP32-S3와의 블루투스 클래식 연결을 관리하고
 * 데이터 송수신을 처리합니다.
 */
class BluetoothManager(private val context: Context) {
    
    companion object {
        private const val TAG = "BluetoothManager"
        
        // M5Stack Core3 블루투스 장치 이름
        const val M5STACK_DEVICE_NAME = "M5Stack-Core3"
        
        // SPP UUID (Serial Port Profile)
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        
        // 메시지 구분자
        private const val MESSAGE_DELIMITER = "\n"
    }
    
    // 블루투스 어댑터
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()
    
    // 연결된 소켓
    private var bluetoothSocket: BluetoothSocket? = null
    
    // 입출력 스트림
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    
    // 연결 상태
    private var isConnected = false
    
    // 수신 리스너
    private var messageListener: ((String) -> Unit)? = null
    
    // 연결 상태 리스너
    private var connectionListener: ((Boolean) -> Unit)? = null
    
    // 코루틴 스코프
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    /**
     * 블루투스 지원 여부 확인
     */
    fun isBluetoothSupported(): Boolean {
        return bluetoothAdapter != null
    }
    
    /**
     * 블루투스 활성화 여부 확인
     */
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }
    
    /**
     * 페어링된 장치 목록 가져오기
     */
    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        if (!hasBluetoothPermissions()) {
            Log.w(TAG, "블루투스 권한이 없습니다")
            return emptyList()
        }
        
        return bluetoothAdapter?.bondedDevices?.toList() ?: emptyList()
    }
    
    /**
     * M5Stack 장치 찾기
     */
    @SuppressLint("MissingPermission")
    fun findM5StackDevice(): BluetoothDevice? {
        if (!hasBluetoothPermissions()) {
            Log.w(TAG, "블루투스 권한이 없습니다")
            return null
        }
        
        return getPairedDevices().find { 
            it.name?.contains("M5Stack", ignoreCase = true) == true 
        }
    }
    
    /**
     * 장치에 연결
     */
    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice, onResult: (Boolean, String) -> Unit) {
        if (isConnected) {
            onResult(false, "이미 연결되어 있습니다")
            return
        }
        
        if (!hasBluetoothPermissions()) {
            onResult(false, "블루투스 권한이 필요합니다")
            return
        }
        
        scope.launch {
            try {
                Log.d(TAG, "장치에 연결 중: ${device.name}")
                
                // 소켓 생성
                bluetoothSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
                
                // 연결 시도
                bluetoothAdapter?.cancelDiscovery()
                bluetoothSocket?.connect()
                
                // 스트림 초기화
                inputStream = bluetoothSocket?.inputStream
                outputStream = bluetoothSocket?.outputStream
                
                isConnected = true
                
                withContext(Dispatchers.Main) {
                    onResult(true, "연결 성공")
                    connectionListener?.invoke(true)
                }
                
                Log.i(TAG, "블루투스 연결 성공")
                
                // 수신 리스너 시작
                startListening()
                
            } catch (e: IOException) {
                Log.e(TAG, "연결 실패", e)
                disconnect()
                
                withContext(Dispatchers.Main) {
                    onResult(false, "연결 실패: ${e.message}")
                }
            }
        }
    }
    
    /**
     * 연결 해제
     */
    fun disconnect() {
        scope.launch {
            try {
                isConnected = false
                
                inputStream?.close()
                outputStream?.close()
                bluetoothSocket?.close()
                
                inputStream = null
                outputStream = null
                bluetoothSocket = null
                
                withContext(Dispatchers.Main) {
                    connectionListener?.invoke(false)
                }
                
                Log.i(TAG, "블루투스 연결 해제됨")
                
            } catch (e: IOException) {
                Log.e(TAG, "연결 해제 중 오류", e)
            }
        }
    }
    
    /**
     * 메시지 전송 (핵심 기능 - 1줄로 사용 가능)
     * 
     * 사용 예시:
     * bluetoothManager.sendMessage("Hello M5Stack!")
     */
    fun sendMessage(message: String) {
        if (!isConnected) {
            Log.w(TAG, "연결되지 않음")
            return
        }
        
        scope.launch {
            try {
                val data = (message + MESSAGE_DELIMITER).toByteArray()
                outputStream?.write(data)
                outputStream?.flush()
                
                Log.d(TAG, "메시지 전송: $message")
                
            } catch (e: IOException) {
                Log.e(TAG, "메시지 전송 실패", e)
                disconnect()
            }
        }
    }
    
    /**
     * 메시지 수신 리스너 시작
     */
    private fun startListening() {
        scope.launch {
            val buffer = ByteArray(1024)
            val stringBuilder = StringBuilder()
            
            try {
                while (isConnected) {
                    val bytesRead = inputStream?.read(buffer) ?: -1
                    
                    if (bytesRead > 0) {
                        val data = String(buffer, 0, bytesRead)
                        stringBuilder.append(data)
                        
                        // 메시지 구분자로 분리
                        val messages = stringBuilder.toString().split(MESSAGE_DELIMITER)
                        
                        // 마지막 메시지는 불완전할 수 있으므로 버퍼에 유지
                        stringBuilder.clear()
                        if (messages.isNotEmpty()) {
                            stringBuilder.append(messages.last())
                        }
                        
                        // 완전한 메시지들 처리
                        for (i in 0 until messages.size - 1) {
                            val message = messages[i].trim()
                            if (message.isNotEmpty()) {
                                Log.d(TAG, "메시지 수신: $message")
                                
                                withContext(Dispatchers.Main) {
                                    messageListener?.invoke(message)
                                }
                            }
                        }
                    }
                }
                
            } catch (e: IOException) {
                Log.e(TAG, "수신 중 오류", e)
                disconnect()
            }
        }
    }
    
    /**
     * 메시지 수신 리스너 설정
     */
    fun setOnMessageReceived(listener: (String) -> Unit) {
        messageListener = listener
    }
    
    /**
     * 연결 상태 리스너 설정
     */
    fun setOnConnectionChanged(listener: (Boolean) -> Unit) {
        connectionListener = listener
    }
    
    /**
     * 현재 연결 상태 반환
     */
    fun isConnected(): Boolean = isConnected
    
    /**
     * 블루투스 권한 확인
     */
    private fun hasBluetoothPermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }
    
    /**
     * 리소스 정리
     */
    fun cleanup() {
        disconnect()
        scope.cancel()
    }
}
