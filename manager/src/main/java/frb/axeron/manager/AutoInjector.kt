package frb.axeron.manager.injection

import android.content.Context
import android.app.ActivityManager
import frb.axeron.manager.ShizukuHelper
import frb.axeron.manager.native.CodmAssist

class AutoInjector(private val context: Context) {

    private val codmAssist = CodmAssist()
    private val targetPackage = "com.activision.callofduty.shooter"

    /**
     * بررسی می‌کند آیا بازی هدف در حال اجرا است یا خیر.
     */
    fun isTargetGameRunning(packageName: String = targetPackage): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningApps = am.runningAppProcesses
        return runningApps?.any { it.processName == packageName } ?: false
    }

    /**
     * فرآیند تزریق تمام قابلیت‌ها به حافظه بازی.
     */
    fun injectAllFeatures() {
        val pid = getPidForPackage(targetPackage)
        
        if (pid != -1) {
            try {
                // اصلاح اصلی: فراخوانی تابع فقط با PID
                // از آنجایی که منطق آدرس‌ها در C++ است، اینجا نباید مقدار اضافه بفرستید
                val success = codmAssist.activateAimAssist(pid)
                
                if (success) {
                    // اگر قابلیت‌های دیگری هم در C++ دارید، به همین شکل فراخوانی کنید
                    // codmAssist.activateHitbox(pid) 
                    println("AxManager: Successfully injected features into PID $pid")
                } else {
                    println("AxManager: Injection failed for PID $pid (Check Shizuku permissions)")
                }
            } catch (e: Exception) {
                println("AxManager: Error during injection: ${e.message}")
            }
        } else {
            println("AxManager: Target game is not running.")
        }
    }

    /**
     * پیدا کردن PID از طریق نام پکیج.
     */
    private fun getPidForPackage(packageName: String): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val runningApps = am.runningAppProcesses
        val process = runningApps?.find { it.processName == packageName }
        return process?.pid ?: -1
    }
}
