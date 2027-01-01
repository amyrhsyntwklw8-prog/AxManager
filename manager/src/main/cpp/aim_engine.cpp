#include <jni.h>
#include "aim_engine.h"

// تغییر از JNICME_API به JNICALL برای سازگاری کامل با NDK
extern "C" JNIEXPORT jboolean JNICALL
Java_frb_axeron_manager_native_CodmAssist_activateAimAssist(JNIEnv* env, jobject thiz, jint pid) {
    // این تابع از سمت اندروید صدا زده می‌شود
    return true; 
}
