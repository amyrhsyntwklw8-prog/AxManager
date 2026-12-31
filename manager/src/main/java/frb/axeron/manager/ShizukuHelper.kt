package frb.axeron.manager

import rikka.shizuku.Shizuku

object ShizukuHelper {
    fun isReady(): Boolean = Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
    
    fun runCommand(cmd: String) {
        try {
            Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
