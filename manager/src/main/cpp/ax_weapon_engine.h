#ifndef AX_WEAPON_ENGINE_H
#define AX_WEAPON_ENGINE_H

#include <string>

namespace AxManager {
    struct RecoilPattern {
        std::string type;
        float offsetX;
        float offsetY;
        float offsetZ;
        float amount;
    };
}

#endif
