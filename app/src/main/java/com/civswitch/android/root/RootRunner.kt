package com.civswitch.android.root

import android.content.Context
import android.util.Log
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader

object RootRunner {

    private const val TAG = "RootRunner"
    const val WORK_DIR = "/data/local/tmp/civswitch"

    init {
        // Initialize libsu configuration
        Shell.enableVerboseLogging = true
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_REDIRECT_STDERR or Shell.FLAG_MOUNT_MASTER)
                .setTimeout(10)
        )
    }

    /**
     * Check whether root (su) access is granted.
     * Initializes the root shell to trigger the Superuser prompt in Magisk/KernelSU.
     */
    suspend fun isRootAvailable(): Boolean = requestRoot()

    /**
     * Explicitly request root access, clearing any stale cached non-root shell.
     */
    suspend fun requestRoot(): Boolean = withContext(Dispatchers.IO) {
        try {
            val cached = Shell.getCachedShell()
            if (cached != null && !cached.isRoot) {
                try { cached.close() } catch (_: Exception) {}
            }
            val shell = Shell.getShell()
            shell.isRoot
        } catch (e: Exception) {
            Log.e(TAG, "Root request failed", e)
            false
        }
    }

    /**
     * Locate a usable Python 3 binary on the rooted device.
     */
    suspend fun findPythonBinary(): String? = withContext(Dispatchers.IO) {
        val candidates = listOf(
            "/data/data/com.termux/files/usr/bin/python3",
            "/data/data/com.termux/files/usr/bin/python",
            "/system/bin/python3",
            "/system/xbin/python3",
            "/data/adb/modules/python/bin/python3",
            "/data/adb/ap/bin/python3"
        )

        for (candidate in candidates) {
            val result = Shell.cmd("test -x $candidate && echo FOUND").exec()
            if (result.out.any { it.contains("FOUND") }) {
                Log.d(TAG, "Found python at: $candidate")
                return@withContext candidate
            }
        }

        // Check PATH
        val whichResult = Shell.cmd("which python3 || which python").exec()
        val foundPath = whichResult.out.firstOrNull { it.isNotBlank() }
        if (!foundPath.isNullOrEmpty() && !foundPath.contains("not found")) {
            return@withContext foundPath.trim()
        }

        null
    }

    /**
     * Stage python helper scripts from assets into /data/local/tmp/civswitch/
     */
    suspend fun stageScripts(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            // Ensure target directory exists in app storage first
            val internalScriptsDir = File(context.filesDir, "scripts")
            if (!internalScriptsDir.exists()) {
                internalScriptsDir.mkdirs()
            }

            val scriptNames = listOf("civswitch.py", "functionfs.py", "macro_player.py")
            for (name in scriptNames) {
                val outFile = File(internalScriptsDir, name)
                context.assets.open("scripts/$name").use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }

            // Copy to /data/local/tmp/civswitch with root permissions
            val setupCmd = """
                mkdir -p $WORK_DIR
                cp -rf ${internalScriptsDir.absolutePath}/* $WORK_DIR/
                chmod -R 755 $WORK_DIR
            """.trimIndent()

            val result = Shell.cmd(setupCmd).exec()
            result.isSuccess
        } catch (e: Exception) {
            Log.e(TAG, "Error staging scripts", e)
            false
        }
    }

    @Volatile
    private var currentProcess: Process? = null

    /**
     * Terminate the currently running root process if any.
     */
    fun terminateCurrentProcess() {
        try {
            currentProcess?.outputStream?.close()
            currentProcess?.destroy()
        } catch (_: Exception) {}
        currentProcess = null
    }

    /**
     * Run a root shell command and capture lines continuously.
     */
    suspend fun runStreamingRootCommand(
        command: String,
        inputData: String? = null,
        onLine: (String) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        var process: Process? = null
        try {
            process = try {
                Runtime.getRuntime().exec(arrayOf("su", "--mount-master"))
            } catch (_: Exception) {
                Runtime.getRuntime().exec("su")
            }
            currentProcess = process
            val outputStream = process.outputStream
            val inputStream = process.inputStream
            val errorStream = process.errorStream

            // Write command
            outputStream.write("$command\n".toByteArray())
            outputStream.flush()

            if (inputData != null) {
                outputStream.write(inputData.toByteArray())
                outputStream.flush()
            }

            // Do not close outputStream here. civswitch.py watch_launcher monitors stdin for EOF.
            // Keeping stdin open signals that the Android app is alive and macro is actively executing.

            val reader = BufferedReader(InputStreamReader(inputStream))
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                line?.let { onLine(it) }
            }

            val errReader = BufferedReader(InputStreamReader(errorStream))
            while (errReader.readLine().also { line = it } != null) {
                line?.let { onLine("[ERR] $it") }
            }

            process.waitFor()
        } catch (e: Exception) {
            onLine("[EXCEPTION] ${e.localizedMessage}")
            -1
        } finally {
            try { process?.outputStream?.close() } catch (_: Exception) {}
            try { process?.inputStream?.close() } catch (_: Exception) {}
            try { process?.errorStream?.close() } catch (_: Exception) {}
            if (currentProcess == process) {
                currentProcess = null
            }
        }
    }

    /**
     * Execute emergency teardown command.
     */
    suspend fun executeTeardown(pythonPath: String): String = withContext(Dispatchers.IO) {
        val cmd = "cd $WORK_DIR && $pythonPath -u civswitch.py teardown"
        val res = Shell.cmd(cmd).exec()
        res.out.joinToString("\n")
    }
}
