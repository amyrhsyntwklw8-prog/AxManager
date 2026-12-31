#ifndef AX_MANAGER_CORE_H
#define AX_MANAGER_CORE_H

#include "ax_aim_assist.h"
#include "ax_hitbox_engine.h"
#include "ax_zoom_engine.h"
#include "ax_graphics_engine.h"
#include "ax_security_engine.h"

namespace AxManager {
    class AxCore {
    public:
        AimAssistConfig aim;
        BodyShotsConfig body;
        // سایر ماژول‌ها در اینجا مدیریت می‌شوند
    };
}
#endif
