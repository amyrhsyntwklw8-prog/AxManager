package frb.axeron.manager

import android.app.Application
import android.util.Log

/**
 * Loads the native library **libcodmmenu.so** as soon as the app process starts.
 *
 * The library name is the file name *without* the `lib` prefix and `.so` suffix.
 * If your file is `libcodmmenu.so`, the argument is `"codmmenu"`.
 */
class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        try {
            System.loadLibrary("codmmenu")
            Log.d("MyApp", "Native libcodmmenu.so loaded successfully")
        } catch (e: UnsatisfiedLinkError) {
            Log.e("MyApp", "Failed to load libcodmmenu.so", e)
        }
    }
}
