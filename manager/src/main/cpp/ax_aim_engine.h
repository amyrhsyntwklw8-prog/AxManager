#ifndef AX_AIM_ENGINE_H
#define AX_AIM_ENGINE_H

namespace AxManager {
    struct AimAssistConfig {
        // داده‌های مستقیم از متن شما
        float decayTime = 0.0f;
        float pitch = 750.0f;
        float yaw = 750.0f;
        bool adsAssist = true;
        bool autoAimInADS = true;
        float strength = 99.0f;
        float smoothing = 99.9f;
    };

    struct BodyShotsConfig {
        bool enabled = true;
        float strength = 90.0f;
        float aimSpeed = 99.0f;
        bool autoLockOnBody = true;
        float deadzone = 0.1f;
        float smoothing = 90.0f;
        float damage = 50.0f;
        float reactionTimeReduction = 0.5f;
    };
}
#endif
