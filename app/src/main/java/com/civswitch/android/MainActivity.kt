package com.civswitch.android

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.civswitch.android.core.UsbGadgetManager
import com.civswitch.android.root.RootRunner
import com.civswitch.android.ui.screens.DiagnosticsScreen
import com.civswitch.android.ui.screens.ExploitScreen
import com.civswitch.android.ui.screens.PersistScreen
import com.civswitch.android.ui.theme.CivSwitchTheme
import com.civswitch.android.ui.theme.SwitchBlue
import com.civswitch.android.ui.theme.SwitchRed
import kotlinx.coroutines.launch

enum class AppTab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    EXPLOIT("Exploit Macro", Icons.Default.Usb),
    PERSISTENCE("Savefile / Payloads", Icons.Default.Save),
    DIAGNOSTICS("Diagnostics", Icons.Default.Info)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep screen on during exploit execution
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()

        setContent {
            CivSwitchTheme {
                MainApp()
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MainApp() {
        val scope = rememberCoroutineScope()
        var selectedTab by remember { mutableStateOf(AppTab.EXPLOIT) }
        var isRootGranted by remember { mutableStateOf(false) }

        var progress by remember { mutableStateOf(UsbGadgetManager.ProgressState()) }
        val logs = remember { mutableStateListOf<String>() }

        val configuration = LocalConfiguration.current
        val isTabletOrLandscape = configuration.screenWidthDp >= 600

        LaunchedEffect(Unit) {
            isRootGranted = RootRunner.isRootAvailable()
            logs.add("[SYS] CivSwitch Android initialized on SM-T870.")
            logs.add(if (isRootGranted) "[SYS] Root access: GRANTED" else "[SYS] Root access: NOT GRANTED (grant in Magisk)")
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row {
                            Text(
                                text = "CivSwitch",
                                style = MaterialTheme.typography.titleLarge,
                                color = SwitchRed
                            )
                            Text(
                                text = " Android",
                                style = MaterialTheme.typography.titleLarge,
                                color = SwitchBlue
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    actions = {
                        if (isRootGranted) {
                            Badge(containerColor = Color(0xFF2EA043), modifier = Modifier.padding(end = 16.dp)) {
                                Text("ROOTED", color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        } else {
                            Button(
                                onClick = {
                                    scope.launch {
                                        logs.add("[SYS] Requesting Superuser permission...")
                                        isRootGranted = RootRunner.requestRoot()
                                        logs.add(if (isRootGranted) "[SYS] Root access: GRANTED" else "[SYS] Root access: DENIED or NOT ROOTED (check Magisk/KernelSU)")
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDA3633)),
                                modifier = Modifier.padding(end = 16.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("GRANT ROOT", color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isTabletOrLandscape) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title) },
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // NavigationRail for tablets (SM-T870) and landscape orientations
                if (isTabletOrLandscape) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        AppTab.entries.forEach { tab ->
                            NavigationRailItem(
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title) },
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab }
                            )
                        }
                    }
                }

                // Tab Content
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    when (selectedTab) {
                        AppTab.EXPLOIT -> {
                            ExploitScreen(
                                progress = progress,
                                logs = logs,
                                isRootGranted = isRootGranted,
                                onRequestRoot = {
                                    scope.launch {
                                        logs.add("[SYS] Requesting Superuser permission...")
                                        isRootGranted = RootRunner.requestRoot()
                                        logs.add(if (isRootGranted) "[SYS] Root access: GRANTED" else "[SYS] Root access: DENIED or NOT ROOTED (check Magisk/KernelSU)")
                                    }
                                },
                                onRunTest = {
                                    UsbGadgetManager.startExecution(
                                        context = this@MainActivity,
                                        scope = scope,
                                        isTestMode = true,
                                        onProgress = { progress = it },
                                        onLog = { logs.add(it) },
                                        onComplete = { ok ->
                                            logs.add(if (ok) "[TEST] Test mode completed successfully!" else "[TEST] Test mode ended.")
                                        }
                                    )
                                },
                                onStartExploit = {
                                    UsbGadgetManager.startExecution(
                                        context = this@MainActivity,
                                        scope = scope,
                                        isTestMode = false,
                                        onProgress = { progress = it },
                                        onLog = { logs.add(it) },
                                        onComplete = { ok ->
                                            if (ok) {
                                                logs.add("[DONE] Exploit payload entered! Loader is now awaiting payloads on port 9026.")
                                                logs.add("[HINT] Switch to the 'Persistence' tab to install the permanent save trigger!")
                                            }
                                        }
                                    )
                                },
                                onStop = {
                                    UsbGadgetManager.stop(scope) { msg -> logs.add(msg) }
                                },
                                onClearLogs = { logs.clear() }
                            )
                        }
                        AppTab.PERSISTENCE -> {
                            PersistScreen()
                        }
                        AppTab.DIAGNOSTICS -> {
                            DiagnosticsScreen()
                        }
                    }
                }
            }
        }
    }
}
