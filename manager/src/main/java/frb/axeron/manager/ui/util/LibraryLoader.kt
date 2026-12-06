package frb.axeron.manager.utils

import android.util.Log

/**
 * این کلاس مسئول بارگذاری امن کتابخانه‌های Native است.
 * فایل‌های libcodmmenu.so و libAres.so باید در مسیر jniLibs باشند.
 */
object LibraryLoader {
    private const val TAG = "AxManager_Loader"

    fun loadNativeLibraries() {
        try {
            // بارگذاری کتابخانه اول
            System.loadLibrary("codmmenu")
            Log.d(TAG, "✅ libcodmmenu loaded successfully")

            // بارگذاری کتابخانه دوم
            System.loadLibrary("Ares")
            Log.d(TAG, "✅ libAres loaded successfully")
            
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "❌ Failed to load native libraries: ${e.message}")
            // اینجا می‌توانید مدیریت خطا برای جلوگیری از کرش انجام دهید
        } catch (e: Exception) {
            Log.e(TAG, "❌ Unexpected error during library loading: ${e.message}")
        }
    }
}
