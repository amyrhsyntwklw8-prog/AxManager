#include <jni.h>
#include "AdaptiveZoomLib.hpp"

// ایجاد یک نمونه از مدیریت زوم در حافظه Native
ZoomManager globalManager;

// تابع کمکی برای بارگذاری در ابتدای اجرای کتابخانه
extern "C" 
JNIEXPORT void JNICALL
Java_ir_axmanager_NativeZoomLib_initLibrary(JNIEnv *env, jobject thiz) {
    globalManager.loadPresets();
}

// تابع اصلی برای فعال‌سازی پروفایل از سمت اندروید
extern "C"
JNIEXPORT jboolean JNICALL
Java_ir_axmanager_NativeZoomLib_activateProfile(JNIEnv *env, jobject thiz, jstring profile_name) {
    const char *name = env->GetStringUTFChars(profile_name, nullptr);
    bool success = globalManager.applyProfile(name);
    env->ReleaseStringUTFChars(profile_name, name);
    return success;
}

// پیاده‌سازی متدها
void ZoomManager::loadPresets() {
    // اینجا همان دیتاهایی که فرستادی قرار می‌گیرد
    profiles["Neural_1"] = {true, true, "Neural", 0.989, 0.9558, 0.896, 0.7816, 0.7498, 0.6528, 0.6232, 0.5021, 0.4428, 0.8555, 0.934, 0.9082, 27, 0.866, true, false};
    profiles["GodZoom_1"] = {true, true, "GodZoom", 0.9881, 0.961, 0.8563, 0.8539, 0.6923, 0.645, 0.5526, 0.556, 0.5117, 0.8692, 0.8785, 0.8721, 17, 0.8964, true, true};
    // ... بقیه پروفایل‌ها را اینجا اضافه کن
}

bool ZoomManager::applyProfile(const std::string& profileName) {
    return profiles.find(profileName) != profiles.end();
}
