package ir.axmanager

class NativeZoomLib {
    companion object {
        init {
            // این خط فایل .so را از داخل اپلیکیشن بارگذاری می‌کند
            System.loadLibrary("ax_zoom_engine")
        }
    }

    // این توابع باید دقیقاً با نام‌هایی که در C++ تعریف کردی یکی باشند
    external fun initLibrary()
    external fun activateProfile(profileName: String): Boolean
}
