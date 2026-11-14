package com.civswitch.android.core

import android.content.Context
import android.util.Log
import com.civswitch.android.root.RootRunner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

object UsbGadgetManager {

    private const val TAG = "UsbGadgetManager"

    data class ProgressState(
        val isRunning: Boolean = false,
        val currentBatch: Int = 0,
        val totalBatches: Int = 87,
        val percent: Int = 0,
        val currentPreview: String = "",
        val etaSeconds: Int = 0,
        val statusMessage: String = "Idle"
    )

    private var activeJob: Job? = null
    private val isStopping = AtomicBoolean(false)

    /**
     * Start the typing exploit or test sequence.
     */
    fun startExecution(
        context: Context,
        scope: CoroutineScope,
        isTestMode: Boolean,
        onProgress: (ProgressState) -> Unit,
        onLog: (String) -> Unit,
        onComplete: (Boolean) -> Unit
    ) {
        if (activeJob?.isActive == true) {
            onLog("A macro session is already running!")
            return
        }

        isStopping.set(false)
        activeJob = scope.launch(Dispatchers.IO) {
            onProgress(
                ProgressState(
                    isRunning = true,
                    statusMessage = "Checking root and environment..."
                )
            )

            // 1. Verify root
            if (!RootRunner.isRootAvailable()) {
                onLog("[ERR] Root permission is not granted. Please grant Superuser in Magisk/KernelSU.")
                onProgress(ProgressState(isRunning = false, statusMessage = "Root denied"))
                onComplete(false)
                return@launch
            }

            // 2. Locate Python binary
            val python = RootRunner.findPythonBinary()
            if (python == null) {
                onLog("[ERR] Python 3 not found on device! Please install Python in Termux ('pkg install python') or a Magisk module.")
                onProgress(ProgressState(isRunning = false, statusMessage = "Python 3 not found"))
                onComplete(false)
                return@launch
            }
            onLog("Using Python binary: $python")

            // 3. Stage helper scripts
            onLog("Staging USB scripts to ${RootRunner.WORK_DIR}...")
            val staged = RootRunner.stageScripts(context)
            if (!staged) {
                onLog("[ERR] Failed to stage scripts into ${RootRunner.WORK_DIR}")
                onProgress(ProgressState(isRunning = false, statusMessage = "Staging failed"))
                onComplete(false)
                return@launch
            }

            // 4. Prepare lines
            val lines: List<String> = if (isTestMode) {
                MacroEngine.getTestPayload()
            } else {
                MacroEngine.loadPayloadFromAssets(context, "payload.txt")
            }

            val totalBatches = lines.size
            val jsonPayload = JSONObject().apply {
                put("lines", JSONArray(lines))
            }.toString()

            val mode = if (isTestMode) "test" else "run"
            val cmd = "cd ${RootRunner.WORK_DIR} && $python -u civswitch.py $mode"

            onLog("Starting USB gadget in $mode mode ($totalBatches batches)...")
            onProgress(
                ProgressState(
                    isRunning = true,
                    totalBatches = totalBatches,
                    statusMessage = "Setting up USB Gadget and waiting for Switch connection..."
                )
            )

            val startTime = System.currentTimeMillis()
            var lastBatch = 0

            val exitCode = RootRunner.runStreamingRootCommand(cmd, jsonPayload + "\n") { line ->
                onLog(line)

                // Match progress e.g. "[ 14%] Batch 12/87: preview..."
                val batchRegex = Regex("""\[\s*(\d+)%\]\s*Batch\s*(\d+)/(\d+):\s*(.*)""")
                val match = batchRegex.find(line)
                if (match != null) {
                    val pct = match.groupValues[1].toIntOrNull() ?: 0
                    val batch = match.groupValues[2].toIntOrNull() ?: 0
                    val total = match.groupValues[3].toIntOrNull() ?: totalBatches
                    val preview = match.groupValues[4]

                    lastBatch = batch
                    val elapsedSec = ((System.currentTimeMillis() - startTime) / 1000).toInt()
                    val etaSec = if (batch > 0) {
                        val perBatchSec = elapsedSec.toFloat() / batch
                        ((total - batch) * perBatchSec).toInt()
                    } else {
                        total * 11
                    }

                    onProgress(
                        ProgressState(
                            isRunning = true,
                            currentBatch = batch,
                            totalBatches = total,
                            percent = pct,
                            currentPreview = preview,
                            etaSeconds = etaSec,
                            statusMessage = "Typing batch $batch of $total..."
                        )
                    )
                }
            }

            val success = exitCode == 0 && !isStopping.get()
            onLog(if (success) "Session completed successfully! Exit code: 0" else "Session terminated with exit code: $exitCode")

            onProgress(
                ProgressState(
                    isRunning = false,
                    currentBatch = if (success) totalBatches else lastBatch,
                    totalBatches = totalBatches,
                    percent = if (success) 100 else 0,
                    statusMessage = if (success) "Done! Switch loader active on port 9026" else "Terminated"
                )
            )
            onComplete(success)
        }
    }

    /**
     * Stop the current session and restore Android USB immediately.
     */
    fun stop(scope: CoroutineScope, onLog: (String) -> Unit) {
        isStopping.set(true)
        RootRunner.terminateCurrentProcess()
        activeJob?.cancel()
        activeJob = null

        scope.launch(Dispatchers.IO) {
            onLog("Emergency stop triggered: restoring USB state...")
            val success = StateRecovery.forceRestoreUsb()
            onLog(if (success) "USB restored to default (MTP/ADB)." else "Warning: manual restore returned non-zero.")
        }
    }
}
