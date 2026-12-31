#ifndef AX_HITBOX_ENGINE_H
#define AX_HITBOX_ENGINE_H
#include <string>
#include <vector>

namespace AxManager {
    struct HitboxNode {
        std::string part; // head, body, legs
        float offset[3];
        float scale[3];
        float multiplier;
        int priority;
        std::string interaction; // player_attack, enemy_attack
    };

    class HitboxManager {
    public:
        // داده‌های دقیق از متن شما برای کاراکترها
        std::vector<HitboxNode> characterHitboxes = {
            {"soldier_head", {0, 1, 2}, {0.3, 0.3, 0.3}, 2.5, 999, "player_attack"},
            {"soldier_body", {0, 0.7, 0}, {0.6, 1.4, 0.4}, 1.0, 999, "player_attack"},
            {"soldier_legs", {0, 0.2, 0}, {0.5, 0.8, 0.4}, 0.7, 999, "player_attack"}
        };
    };
}
#endif
