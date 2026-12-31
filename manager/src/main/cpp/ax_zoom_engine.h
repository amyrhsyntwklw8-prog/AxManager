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
    public:
        std::map<std::string, ZoomProfile> profiles = {
            {"GodZoom", {"GodZoom", 0.9928, 0.955, 0.9182, 0.7702, 0.7379, 0.6788, 0.6397, 0.4973, 0.481, 0.8111, 0.9175, 0.9052, 31}},
            {"Neural_V1", {"Neural", 0.9967, 0.9187, 0.8618, 0.8059, 0.6903, 0.674, 0.6269, 0.5635, 0.5212, 0.812, 0.8679, 0.8618, 24}},
            {"Neural_V2", {"Neural", 0.9932, 0.9903, 0.8654, 0.7617, 0.6949, 0.6749, 0.5716, 0.5352, 0.5322, 0.8773, 0.8807, 0.8538, 28}}
        };
    };
}
#endif
