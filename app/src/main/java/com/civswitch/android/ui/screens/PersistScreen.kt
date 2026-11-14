package com.civswitch.android.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.civswitch.android.core.NetworkClient
import com.civswitch.android.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun PersistScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var switchIp by remember { mutableStateOf("192.168.1.") }
    var portText by remember { mutableStateOf("9026") }
    var customJs by remember { mutableStateOf("log('Hello from CivSwitch Android Tab S7!');") }
    var isInstalling by remember { mutableStateOf(false) }
    var isSending by remember { mutableStateOf(false) }

    val logs = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty()) {
            listState.animateScrollToItem(logs.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Target Configuration Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = SwitchBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Remote Console Target",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = switchIp,
                        onValueChange = { switchIp = it },
                        label = { Text("Switch IP Address") },
                        placeholder = { Text("e.g. 192.168.1.120") },
                        modifier = Modifier.weight(2f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SwitchBlue,
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )

                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it },
                        label = { Text("Port") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SwitchBlue,
                            unfocusedBorderColor = Color.Gray,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Persistent Bootloader Installer Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Save, contentDescription = null, tint = StatusGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Persistent Savefile Trigger",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Installs the bootloader into single-player saves. From then on, every boot: launch Civilization VII → Load Game → exploit runs automatically!",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        val port = portText.toIntOrNull() ?: 9026
                        isInstalling = true
                        logs.add("[INFO] Starting persistent installation on $switchIp:$port...")
                        scope.launch {
                            val success = NetworkClient.installPersistence(context, switchIp.trim(), port) { msg ->
                                logs.add(msg)
                            }
                            isInstalling = false
                            if (success) {
                                logs.add("[SUCCESS] Persistence installed! You can now reboot and choose Load Game.")
                            }
                        }
                    },
                    enabled = !isInstalling && switchIp.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isInstalling) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Installing Persistence...")
                    } else {
                        Icon(Icons.Default.DownloadDone, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Install Persistent Bootloader")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Custom Payload Sender Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Send Custom JavaScript Payload",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = customJs,
                    onValueChange = { customJs = it },
                    label = { Text("JavaScript Code") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SwitchBlue,
                        unfocusedBorderColor = Color.Gray,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = {
                        val port = portText.toIntOrNull() ?: 9026
                        isSending = true
                        scope.launch {
                            logs.add("[SEND] Sending JS payload to $switchIp:$port...")
                            val resp = NetworkClient.sendPayload(switchIp.trim(), port, customJs) { msg ->
                                logs.add(msg)
                            }
                            isSending = false
                            logs.add("[RESP] $resp")
                        }
                    },
                    enabled = !isSending && switchIp.isNotBlank() && customJs.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = SwitchBlue),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send to Loader")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Network Activity Terminal
        Text(
            text = "Network Activity Log",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = Color.LightGray
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(TerminalBg, RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                items(logs) { line ->
                    val color = when {
                        line.contains("SUCCESS") || line.contains("INSTALL DONE") -> Color(0xFF7EE787)
                        line.contains("ERROR") || line.contains("EXCEPTION") -> Color(0xFFFF7B72)
                        line.contains("[SEND]") -> StatusYellow
                        else -> Color(0xFFC9D1D9)
                    }
                    Text(
                        text = line,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = color,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}
