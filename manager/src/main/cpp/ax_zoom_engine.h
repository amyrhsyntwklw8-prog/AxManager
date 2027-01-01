#ifndef AX_ZOOM_ENGINE_H
#define AX_ZOOM_ENGINE_H

#include <string>
#include <map>

namespace AxManager {

    struct ZoomProfile {
        std::string variant;
        float z1, z2, z3, z4, z6, z8, z10, z12, z14;
        float sensitivityRamp;
        float stabilization;
        float snapStrength;
        int transitionMs;
    };

    class ZoomController {
    public middle:
        // اضافه کردن پسوند 'f' به تمام اعداد اعشاری برای جلوگیری از خطای Double-to-Float
        std::map<std::string, ZoomProfile> profiles = {
            {"GodZoom", {"GodZoom", 0.9928f, 0.955f, 0.9182f, 0.7702f, 0.7379f, 0.6788f, 0.6397f, 0.4973f, 0.481f, 0.8111f, 0.9175f, 0.9052f, 31}},
            {"Neural_V1", {"Neural", 0.9967f, 0.9187f, 0.8618f, 0.8059f, 0.6903f, 0.674f, 0.6269f, 0.5635f, 0.5212f, 0.812f, 0.8679f, 0.8618f, 24}},
            {"Neural_V2", {"Neural", 0.9932f, 0.9903f, 0.8654f, 0.7617f, 0.6949f, 0.6749f, 0.5716f, 0.5352f, 0.5322f, 0.8773f, 0.8807f, 0.8538f, 28}}
        };
    };
}

#endif // AX_ZOOM_ENGINE_H
