package frb.axeron.manager

import android.app.Application
import frb.axeron.manager.injection.AutoInjector
import kotlinx.coroutines.*

class AxApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        
        // شروع یک حلقه بی‌پایان در پس‌زمینه برای پیدا کردن بازی
        startBackgroundService()
    }

    private fun startBackgroundService() {
        applicationScope.launch {
            val injector = AutoInjector(this@AxApplication)
            while (isActive) {
                // چک کردن اینکه آیا بازی باز است؟
                if (injector.isTargetGameRunning("com.activision.callofduty.shooter")) {
                    // اگر بازی باز بود، عملیات تزریق را شروع کن
                    injector.injectAllFeatures()
                    
                    // برای اینکه مدام دستور ندهد و سیستم سنگین نشود، یک وقفه ایجاد می‌کنیم
                    delay(60000) // هر یک دقیقه یکبار چک کن
                } else {
                    delay(3000) // اگر بازی باز نبود، هر ۳ ثانیه یکبار چک کن
                }
            }
        }
    }
}
