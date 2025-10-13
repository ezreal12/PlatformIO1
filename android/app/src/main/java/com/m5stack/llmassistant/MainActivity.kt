package com.m5stack.llmassistant

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.m5stack.llmassistant.databinding.ActivityMainBinding
import java.text.SimpleDateFormat
import java.util.*

/**
 * M5Stack Core3 LLM Assistant - Android App
 * 
 * 이 앱은 M5Stack Core3와 블루투스로 연결하여
 * LLM의 응답을 실시간으로 수신합니다.
 */
class MainActivity : AppCompatActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
        private const val REQUEST_ENABLE_BT = 1
        private const val REQUEST_PERMISSIONS = 2
    }
    
    // View Binding
    private lateinit var binding: ActivityMainBinding
    
    // 블루투스 매니저
    private lateinit var bluetoothManager: BluetoothManager
    
    // 수신 메시지 로그
    private val messageLog = mutableListOf<String>()
    private lateinit var logAdapter: ArrayAdapter<String>
    
    // 시간 포맷터
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // View Binding 초기화
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        // 블루투스 매니저 초기화
        bluetoothManager = BluetoothManager(this)
        
        // UI 초기화
        setupUI()
        
        // 권한 확인
        checkPermissions()
        
        // 블루투스 활성화 확인
        checkBluetoothEnabled()
    }
    
    /**
     * UI 초기화
     */
    private fun setupUI() {
        // 로그 리스트뷰 초기화
        logAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, messageLog)
        binding.lvMessages.adapter = logAdapter
        
        // 연결 버튼
        binding.btnConnect.setOnClickListener {
            if (bluetoothManager.isConnected()) {
                disconnect()
            } else {
                showDeviceSelectionDialog()
            }
        }
        
        // 클리어 버튼
        binding.btnClear.setOnClickListener {
            clearLog()
        }
        
        // 테스트 전송 버튼
        binding.btnSendTest.setOnClickListener {
            sendTestMessage()
        }
        
        // 블루투스 리스너 설정
        bluetoothManager.setOnMessageReceived { message ->
            runOnUiThread {
                addLog("수신: $message")
            }
        }
        
        bluetoothManager.setOnConnectionChanged { connected ->
            runOnUiThread {
                updateConnectionStatus(connected)
            }
        }
        
        // 초기 상태 설정
        updateConnectionStatus(false)
    }
    
    /**
     * 장치 선택 다이얼로그 표시
     */
    private fun showDeviceSelectionDialog() {
        val devices = bluetoothManager.getPairedDevices()
        
        if (devices.isEmpty()) {
            Toast.makeText(this, "페어링된 블루투스 장치가 없습니다", Toast.LENGTH_SHORT).show()
            return
        }
        
        val deviceNames = devices.map { it.name ?: "알 수 없는 장치" }.toTypedArray()
        
        AlertDialog.Builder(this)
            .setTitle("블루투스 장치 선택")
            .setItems(deviceNames) { _, which ->
                connectToDevice(devices[which])
            }
            .setNegativeButton("취소", null)
            .show()
    }
    
    /**
     * 장치에 연결
     */
    private fun connectToDevice(device: BluetoothDevice) {
        addLog("연결 시도 중: ${device.name}")
        binding.btnConnect.isEnabled = false
        
        bluetoothManager.connect(device) { success, message ->
            runOnUiThread {
                binding.btnConnect.isEnabled = true
                
                if (success) {
                    addLog("✓ 연결 성공!")
                    Toast.makeText(this, "연결됨", Toast.LENGTH_SHORT).show()
                } else {
                    addLog("✗ 연결 실패: $message")
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
    
    /**
     * 연결 해제
     */
    private fun disconnect() {
        bluetoothManager.disconnect()
        addLog("연결 해제됨")
        Toast.makeText(this, "연결 해제됨", Toast.LENGTH_SHORT).show()
    }
    
    /**
     * 연결 상태 UI 업데이트
     */
    private fun updateConnectionStatus(connected: Boolean) {
        if (connected) {
            binding.tvStatus.text = "연결됨"
            binding.tvStatus.setTextColor(getColor(android.R.color.holo_green_dark))
            binding.btnConnect.text = "연결 해제"
            binding.btnSendTest.isEnabled = true
        } else {
            binding.tvStatus.text = "연결 안됨"
            binding.tvStatus.setTextColor(getColor(android.R.color.holo_red_dark))
            binding.btnConnect.text = "연결"
            binding.btnSendTest.isEnabled = false
        }
    }
    
    /**
     * 로그 추가
     */
    private fun addLog(message: String) {
        val timestamp = timeFormatter.format(Date())
        val logMessage = "[$timestamp] $message"
        
        messageLog.add(0, logMessage)
        
        // 최대 100개 메시지만 유지
        if (messageLog.size > 100) {
            messageLog.removeAt(messageLog.size - 1)
        }
        
        logAdapter.notifyDataSetChanged()
        
        Log.d(TAG, logMessage)
    }
    
    /**
     * 로그 클리어
     */
    private fun clearLog() {
        messageLog.clear()
        logAdapter.notifyDataSetChanged()
    }
    
    /**
     * 테스트 메시지 전송
     */
    private fun sendTestMessage() {
        val testMessage = "Hello from Android!"
        bluetoothManager.sendMessage(testMessage)
        addLog("전송: $testMessage")
    }
    
    /**
     * 블루투스 활성화 확인
     */
    private fun checkBluetoothEnabled() {
        if (!bluetoothManager.isBluetoothSupported()) {
            Toast.makeText(this, "이 장치는 블루투스를 지원하지 않습니다", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        
        if (!bluetoothManager.isBluetoothEnabled()) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT)
            }
        }
    }
    
    /**
     * 권한 확인
     */
    private fun checkPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        
        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        
        if (permissionsToRequest.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                permissionsToRequest.toTypedArray(),
                REQUEST_PERMISSIONS
            )
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == REQUEST_PERMISSIONS) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                Toast.makeText(this, "권한이 허용되었습니다", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "블루투스 권한이 필요합니다", Toast.LENGTH_LONG).show()
            }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        bluetoothManager.cleanup()
    }
}
