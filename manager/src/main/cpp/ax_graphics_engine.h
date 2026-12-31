#ifndef AX_GRAPHICS_ENGINE_H
#define AX_GRAPHICS_ENGINE_H

namespace AxManager {
    struct GraphicsConfig {
        int frameRateCap = 360;
        bool enableLagFix = true;
        std::string textureQuality = "Off";
        int refreshRate = 120;
        float customFov = 110.0f;
        int resolutionWidth = 576;
        int resolutionHeight = 1280;
    };
}
#endif
