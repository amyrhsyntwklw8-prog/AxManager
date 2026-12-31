package frb.axeron.manager.native

class CodmAssist {
    // این‌ها توابعی هستند که به کد C++ وصل می‌شوند
    external fun activateAimAssist(pid: Int): Boolean
    external fun applyHitbox(pid: Int)
    external fun setAdaptiveZoom(pid: Int, zoomLevel: Float)

    companion object {
        init {
            System.loadLibrary("ax_manager_combined")
        }
    }
}
