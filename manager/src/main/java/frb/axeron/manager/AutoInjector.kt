package frb.axeron.manager.injection

import android.content.Context
import frb.axeron.manager.ShizukuHelper
import frb.axeron.manager.native.CodmAssist

class AutoInjector(private val context: Context) {

    private val codmAssist = CodmAssist()

    // چک کردن اینکه آیا بازی در حال اجراست (با استفاده از ActivityManager)
    fun isTargetGameRunning(packageName: String): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val runningApps = am.runningAppProcesses
        return runningApps?.any { it.processName == packageName } ?: false
    }

    fun injectAllFeatures() {
        // پیدا کردن PID بازی (بسیار مهم برای نوشتن در حافظه)
        val pid = getPidForPackage("com.activision.callofduty.shooter")
        
        if (pid != -1) {
            // حالا تمام قابلیت‌ها را فعال می‌کنیم
            // توجه: آدرس‌ها را باید از فایل C++ خودت برداری
            codmAssist.activateAimAssist(pid, 0x12345678L, 1.0f) // مثال
            // codmAssist.activateHitbox(pid, 0x87654321L) // مثال
            
            println("AxManager: Successfully injected into PID $pid")
        }
    }

    private fun getPidForPackage(packageName: String): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val runningApps = am.runningAppProcesses
        val process = runningApps?.find { it.processName == packageName }
        return process?.pid ?: -1
    }
}
