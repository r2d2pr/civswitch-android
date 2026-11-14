package com.civswitch.android.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.civswitch.android.core.StateRecovery
import com.civswitch.android.root.RootRunner
import com.civswitch.android.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun DiagnosticsScreen() {
    val scope = rememberCoroutineScope()
    var diag by remember { mutableStateOf<StateRecovery.SystemDiagnostics?>(null) }
    var actionResult by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun refresh() {
        isLoading = true
        scope.launch {
            val py = RootRunner.findPythonBinary()
            diag = StateRecovery.getDiagnostics(py)
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "System Diagnostics (SM-T870)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            IconButton(onClick = { refresh() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = SwitchBlue)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hardware & Kernel Status Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Hardware & Kernel Compatibility",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(12.dp))

                DiagRow(
                    label = "Root Privilege (su)",
                    value = if (diag?.isRooted == true) "GRANTED" else "NOT DETECTED",
                    isGood = diag?.isRooted == true
                )

                DiagRow(
                    label = "USB Device Controller (UDC)",
                    value = diag?.udcController ?: "Checking...",
                    isGood = diag?.udcController != null && diag?.udcController != "None"
                )

                DiagRow(
                    label = "SELinux Status",
                    value = diag?.selinuxMode ?: "Checking...",
                    isGood = true
                )

                DiagRow(
                    label = "Kernel FunctionFS Support",
                    value = if (diag?.functionFsSupported == true) "SUPPORTED" else "UNAVAILABLE",
                    isGood = diag?.functionFsSupported == true
                )

                DiagRow(
                    label = "Python 3 Runtime",
                    value = diag?.pythonBinary ?: "Not found in standard paths",
                    isGood = diag?.pythonBinary != null
                )

                DiagRow(
                    label = "Current sys.usb.config",
                    value = diag?.usbConfig ?: "Unknown",
                    isGood = true
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Actions & Emergency Recovery Card
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Recovery & USB Maintenance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "If USB connection hangs, the tablet stops charging, or ADB disconnects, use Force USB Reset to unbind the gadget, reset properties, and resume standard MTP/ADB mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        scope.launch {
                            val ok = StateRecovery.forceRestoreUsb()
                            actionResult = if (ok) "USB state and SELinux restored successfully." else "Failed to execute restore commands."
                            refresh()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SwitchRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Build, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Force Reset USB & Unbind Gadget")
                }

                if (actionResult != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = actionResult ?: "",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = StatusGreen
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String, isGood: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.LightGray
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (isGood) Color(0xFF7EE787) else Color(0xFFFF7B72)
        )
    }
}
