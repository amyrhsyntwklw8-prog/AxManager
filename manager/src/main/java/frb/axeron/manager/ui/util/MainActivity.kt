package frb.axeron.manager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import frb.axeron.manager.utils.LibraryLoader // اضافه کردن این خط

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // مرحله حیاتی: بارگذاری کتابخانه‌ها قبل از هر چیز دیگری
        LibraryLoader.loadNativeLibraries()

        setContent {
            // کدهای مربوط به UI شما (Compose) اینجا قرار می‌گیرد
            // AxManager UI...
        }
    }
}
