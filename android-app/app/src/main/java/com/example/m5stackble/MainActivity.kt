package com.example.m5stackble

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    private lateinit var bleManager: BLEManager
    
    // 상태 변수
    private val isScanning = mutableStateOf(false)
    private val isConnected = mutableStateOf(false)
    private val connectedDevice = mutableStateOf<BluetoothDevice?>(null)
    private val messages = mutableStateListOf<ChatMessage>()
    private val inputText = mutableStateOf("")
    private val errorMessage = mutableStateOf("")
    
    // 권한 요청
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            startBleScan()
        } else {
            errorMessage.value = "권한이 필요합니다"
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        Log.d(TAG, "[TRACE] onCreate() called")
        super.onCreate(savedInstanceState)
        
        Log.d(TAG, "[TRACE] Initializing BLE manager")
        // BLE 매니저 초기화
        bleManager = BLEManager(this).apply {
            Log.d(TAG, "[TRACE] Setting up BLE manager callbacks")
            
            onDeviceFound = { device ->
                Log.d(TAG, "[TRACE] onDeviceFound callback triggered for device: ${device.address}")
                Log.d(TAG, "[TRACE] Device name: ${device.name}")
                runOnUiThread {
                    Log.d(TAG, "[TRACE] Updating connectedDevice state")
                    connectedDevice.value = device
                    Log.d(TAG, "[TRACE] Initiating connection to device")
                    bleManager.connect(device)
                }
            }
            
            onConnectionStateChanged = { connected ->
                Log.d(TAG, "[TRACE] onConnectionStateChanged callback triggered: connected=$connected")
                runOnUiThread {
                    Log.d(TAG, "[TRACE] Updating UI state - isConnected=$connected")
                    isConnected.value = connected
                    isScanning.value = false
                    
                    if (connected) {
                        Log.d(TAG, "[SUCCESS] Device connected - adding success message")
                        val successMessage = ChatMessage(
                            text = "✅ M5Stack에 연결되었습니다!",
                            isFromDevice = true,
                            isSystem = true
                        )
                        messages.add(successMessage)
                        Log.d(TAG, "[TRACE] Success message added. Total messages: ${messages.size}")
                    } else {
                        Log.d(TAG, "[INFO] Device disconnected - adding disconnection message")
                        val disconnectMessage = ChatMessage(
                            text = "❌ 연결이 끊어졌습니다",
                            isFromDevice = true,
                            isSystem = true
                        )
                        messages.add(disconnectMessage)
                        Log.d(TAG, "[TRACE] Disconnect message added. Total messages: ${messages.size}")
                    }
                }
            }
            
            onMessageReceived = { message ->
                Log.d(TAG, "[TRACE] onMessageReceived callback triggered")
                Log.d(TAG, "[DATA] Received message: '$message'")
                Log.d(TAG, "[TRACE] Message length: ${message.length} characters")
                
                // 메시지 내용 분석
                if (message.isBlank()) {
                    Log.w(TAG, "[WARNING] Received blank message")
                } else if (message.any { it.isISOControl() && it != '\n' && it != '\r' && it != '\t' }) {
                    Log.w(TAG, "[WARNING] Message contains unexpected control characters")
                    message.forEachIndexed { index, char ->
                        if (char.isISOControl() && char != '\n' && char != '\r' && char != '\t') {
                            Log.d(TAG, "[TRACE] Control char at pos $index: code=${char.code}, char='${char.toString().replace("\n", "\\n").replace("\r", "\\r")}'")
                        }
                    }
                }
                
                runOnUiThread {
                    Log.d(TAG, "[TRACE] Adding message to UI")
                    val chatMessage = ChatMessage(
                        text = message,
                        isFromDevice = true,
                        isSystem = false
                    )
                    messages.add(chatMessage)
                    Log.d(TAG, "[SUCCESS] Message added to UI. Total messages: ${messages.size}")
                }
            }
            
            onError = { error ->
                Log.e(TAG, "[ERROR] BLE error callback triggered: $error")
                runOnUiThread {
                    Log.d(TAG, "[TRACE] Updating error message state")
                    errorMessage.value = error
                    
                    Log.d(TAG, "[TRACE] Adding error message to UI")
                    val errorChatMessage = ChatMessage(
                        text = "⚠️ 오류: $error",
                        isFromDevice = true,
                        isSystem = true
                    )
                    messages.add(errorChatMessage)
                    Log.d(TAG, "[TRACE] Error message added. Total messages: ${messages.size}")
                }
            }
        }
        
        Log.d(TAG, "[SUCCESS] BLE manager initialized with all callbacks")
        
        Log.d(TAG, "[TRACE] Setting up Compose UI")
        setContent {
            M5StackBLETheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
        
        Log.d(TAG, "[SUCCESS] onCreate() completed")
    }
    
    @Composable
    fun MainScreen() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // 상단 상태 표시
            ConnectionStatus()
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 메시지 리스트
            MessageList(
                modifier = Modifier.weight(1f)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 입력 영역
            if (isConnected.value) {
                MessageInput()
            } else {
                ConnectButton()
            }
        }
    }
    
    @Composable
    fun ConnectionStatus() {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isConnected.value) 
                    Color(0xFF4CAF50) 
                else 
                    Color(0xFFFF9800)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "M5Stack BLE Assistant",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isConnected.value) 
                            "연결됨" 
                        else if (isScanning.value) 
                            "스캔 중..." 
                        else 
                            "연결 안됨",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                
                if (isConnected.value) {
                    IconButton(
                        onClick = { 
                            bleManager.disconnect()
                        }
                    ) {
                        Text("❌", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
    
    @Composable
    fun MessageList(modifier: Modifier = Modifier) {
        val listState = rememberLazyListState()
        
        // 새 메시지가 추가되면 자동 스크롤
        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.size - 1)
            }
        }
        
        Card(
            modifier = modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                state = listState
            ) {
                items(messages) { message ->
                    MessageItem(message)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
    
    @Composable
    fun MessageItem(message: ChatMessage) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.isFromDevice) 
                Arrangement.Start 
            else 
                Arrangement.End
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        message.isSystem -> Color(0xFFE0E0E0)
                        message.isFromDevice -> Color(0xFFBBDEFB)
                        else -> Color(0xFFC8E6C9)
                    }
                ),
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                Text(
                    text = message.text,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
    
    @Composable
    fun MessageInput() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText.value,
                onValueChange = { inputText.value = it },
                modifier = Modifier.weight(1f),
                label = { Text("메시지 입력") },
                placeholder = { Text("질문을 입력하세요...") }
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Button(
                onClick = { sendMessage() },
                enabled = inputText.value.isNotBlank()
            ) {
                Text("전송")
            }
        }
    }
    
    @Composable
    fun ConnectButton() {
        Button(
            onClick = { requestPermissionsAndScan() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isScanning.value
        ) {
            Text(
                text = if (isScanning.value) 
                    "스캔 중..." 
                else 
                    "M5Stack 연결하기"
            )
        }
    }
    
    private fun sendMessage() {
        Log.d(TAG, "[TRACE] sendMessage() called")
        val message = inputText.value.trim()
        Log.d(TAG, "[TRACE] Message to send: '$message'")
        Log.d(TAG, "[TRACE] Message length: ${message.length} characters")
        
        if (message.isBlank()) {
            Log.w(TAG, "[WARNING] Attempted to send blank message - ignoring")
            return
        }
        
        Log.d(TAG, "[TRACE] Adding user message to UI")
        val userMessage = ChatMessage(
            text = message,
            isFromDevice = false,
            isSystem = false
        )
        messages.add(userMessage)
        Log.d(TAG, "[SUCCESS] User message added. Total messages: ${messages.size}")
        
        Log.d(TAG, "[TRACE] Sending message via BLE manager")
        bleManager.sendMessage(message)
        
        Log.d(TAG, "[TRACE] Clearing input text")
        inputText.value = ""
        
        Log.d(TAG, "[SUCCESS] sendMessage() completed")
    }
    
    private fun requestPermissionsAndScan() {
        Log.d(TAG, "[TRACE] requestPermissionsAndScan() called")
        Log.d(TAG, "[TRACE] Android version: ${Build.VERSION.SDK_INT}")
        
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Log.d(TAG, "[TRACE] Using Android S+ permissions")
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            Log.d(TAG, "[TRACE] Using legacy permissions")
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
        
        Log.d(TAG, "[TRACE] Checking ${permissions.size} permissions")
        permissions.forEachIndexed { index, permission ->
            val isGranted = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
            Log.d(TAG, "[TRACE] Permission $index: $permission = $isGranted")
        }
        
        val allPermissionsGranted = permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        
        Log.d(TAG, "[TRACE] All permissions granted: $allPermissionsGranted")
        
        if (allPermissionsGranted) {
            Log.d(TAG, "[SUCCESS] All permissions granted - starting BLE scan")
            startBleScan()
        } else {
            Log.d(TAG, "[TRACE] Some permissions missing - requesting permissions")
            permissionLauncher.launch(permissions)
        }
    }
    
    private fun startBleScan() {
        Log.d(TAG, "[TRACE] startBleScan() called")
        
        Log.d(TAG, "[TRACE] Checking if Bluetooth is enabled")
        if (!bleManager.isBluetoothEnabled()) {
            Log.e(TAG, "[ERROR] Bluetooth is not enabled")
            errorMessage.value = "Bluetooth를 켜주세요"
            return
        }
        
        Log.d(TAG, "[SUCCESS] Bluetooth is enabled")
        Log.d(TAG, "[TRACE] Setting scanning state to true")
        isScanning.value = true
        
        Log.d(TAG, "[TRACE] Adding scan start message to UI")
        val scanMessage = ChatMessage(
            text = "🔍 M5Stack 장치를 검색 중...",
            isFromDevice = true,
            isSystem = true
        )
        messages.add(scanMessage)
        Log.d(TAG, "[SUCCESS] Scan message added. Total messages: ${messages.size}")
        
        Log.d(TAG, "[TRACE] Starting BLE scan via BLE manager")
        bleManager.startScan()
        Log.d(TAG, "[SUCCESS] BLE scan initiated")
    }
    
    override fun onDestroy() {
        Log.d(TAG, "[TRACE] onDestroy() called")
        super.onDestroy()
        
        Log.d(TAG, "[TRACE] Disconnecting BLE manager")
        bleManager.disconnect()
        Log.d(TAG, "[SUCCESS] onDestroy() completed")
    }
}

// 채팅 메시지 데이터 클래스
data class ChatMessage(
    val text: String,
    val isFromDevice: Boolean,
    val isSystem: Boolean = false
)

// 테마
@Composable
fun M5StackBLETheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF1976D2),
            secondary = Color(0xFF388E3C),
            background = Color(0xFFF5F5F5)
        ),
        content = content
    )
}
