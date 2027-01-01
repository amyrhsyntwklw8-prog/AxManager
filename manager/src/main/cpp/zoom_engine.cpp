#include <jni.h>
#include "zoom_engine.h"

// تغییر JNICME_API به JNICALL
extern "C" JNIEXPORT void JNICALL
Java_frb_axeron_manager_native_CodmAssist_setAdaptiveZoom(JNIEnv* env, jobject thiz, jint pid, jfloat zoomLevel) {
    // منطق Zoom
}
