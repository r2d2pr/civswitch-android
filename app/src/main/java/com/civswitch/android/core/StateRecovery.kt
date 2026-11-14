package com.civswitch.android.core

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object StateRecovery {

    data class SystemDiagnostics(
        val isRooted: Boolean,
        val selinuxMode: String,
        val udcController: String,
        val usbConfig: String,
        val usbState: String,
        val functionFsSupported: Boolean,
        val pythonBinary: String?
    )

    suspend fun getDiagnostics(pythonPath: String?): SystemDiagnostics = withContext(Dispatchers.IO) {
        val rooted = try { Shell.isAppGrantedRoot() == true } catch (_: Exception) { false }

        var selinux = "Unknown"
        var udc = "None detected"
        var usbConfig = "Unknown"
        var usbState = "Unknown"
        var ffsSupported = false

        if (rooted) {
            val seResult = Shell.cmd("getenforce").exec()
            selinux = seResult.out.firstOrNull()?.trim() ?: "Unknown"

            val udcResult = Shell.cmd("ls /sys/class/udc").exec()
            udc = udcResult.out.firstOrNull()?.trim() ?: "None"

            val propConfig = Shell.cmd("getprop sys.usb.config").exec()
            usbConfig = propConfig.out.firstOrNull()?.trim() ?: ""

            val propState = Shell.cmd("getprop sys.usb.state").exec()
            usbState = propState.out.firstOrNull()?.trim() ?: ""

            val ffsCheck = Shell.cmd("grep -q functionfs /proc/filesystems && echo YES").exec()
            ffsSupported = ffsCheck.out.any { it.contains("YES") }
        }

        SystemDiagnostics(
            isRooted = rooted,
            selinuxMode = selinux,
            udcController = udc,
            usbConfig = usbConfig,
            usbState = usbState,
            functionFsSupported = ffsSupported,
            pythonBinary = pythonPath
        )
    }

    /**
     * Force reset USB and remove stale locks.
     */
    suspend fun forceRestoreUsb(): Boolean = withContext(Dispatchers.IO) {
        val cmds = """
            # Unbind any custom UDC
            for f in /sys/kernel/config/usb_gadget/*/UDC /config/usb_gadget/*/UDC; do
                [ -f "${'$'}f" ] && echo "" > "${'$'}f" 2>/dev/null || true
            done
            # Remove locks
            rm -rf /data/local/tmp/civswitch-state /dev/usb-ffs/civswitch
            # Reset USB properties
            setprop sys.usb.configfs 1
            setprop sys.usb.config mtp,adb
            start adbd 2>/dev/null || true
        """.trimIndent()

        val res = Shell.cmd(cmds).exec()
        res.isSuccess
    }
}
