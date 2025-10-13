package com.example.m5stackble

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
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
        super.onCreate(savedInstanceState)
        
        // BLE 매니저 초기화
        bleManager = BLEManager(this).apply {
            onDeviceFound = { device ->
                runOnUiThread {
                    connectedDevice.value = device
                    bleManager.connect(device)
                }
            }
            
            onConnectionStateChanged = { connected ->
                runOnUiThread {
                    isConnected.value = connected
                    isScanning.value = false
                    
                    if (connected) {
                        messages.add(ChatMessage(
                            text = "✅ M5Stack에 연결되었습니다!",
                            isFromDevice = true,
                            isSystem = true
                        ))
                    } else {
                        messages.add(ChatMessage(
                            text = "❌ 연결이 끊어졌습니다",
                            isFromDevice = true,
                            isSystem = true
                        ))
                    }
                }
            }
            
            onMessageReceived = { message ->
                runOnUiThread {
                    messages.add(ChatMessage(
                        text = message,
                        isFromDevice = true,
                        isSystem = false
                    ))
                }
            }
            
            onError = { error ->
                runOnUiThread {
                    errorMessage.value = error
                    messages.add(ChatMessage(
                        text = "⚠️ 오류: $error",
                        isFromDevice = true,
                        isSystem = true
                    ))
                }
            }
        }
        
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
        val message = inputText.value.trim()
        if (message.isBlank()) return
        
        messages.add(ChatMessage(
            text = message,
            isFromDevice = false,
            isSystem = false
        ))
        
        bleManager.sendMessage(message)
        inputText.value = ""
    }
    
    private fun requestPermissionsAndScan() {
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
        
        val allPermissionsGranted = permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        
        if (allPermissionsGranted) {
            startBleScan()
        } else {
            permissionLauncher.launch(permissions)
        }
    }
    
    private fun startBleScan() {
        if (!bleManager.isBluetoothEnabled()) {
            errorMessage.value = "Bluetooth를 켜주세요"
            return
        }
        
        isScanning.value = true
        messages.add(ChatMessage(
            text = "🔍 M5Stack 장치를 검색 중...",
            isFromDevice = true,
            isSystem = true
        ))
        
        bleManager.startScan()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        bleManager.disconnect()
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
