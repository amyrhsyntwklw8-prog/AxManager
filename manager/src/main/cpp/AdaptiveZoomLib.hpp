#ifndef ADAPTIVE_ZOOM_LIB_H
#define ADAPTIVE_ZOOM_LIB_H

#include <string>
#include <unordered_map>

struct AdaptiveZoomSettings {
    bool enabled;
    bool autoAdjust;
    std::string zoomVariant;
    double zoom1x;
    double zoom2x;
    double zoom3x;
    double zoom4x;
    double zoom6x;
    double zoom8x;
    double zoom10x;
    double zoom12x;
    double zoom14x;
    double sensitivityRamp;
    double zoomStabilization;
    double zoomSnapStrength;
    int transitionSpeedMs;
    double stabBoostAtZoom;
    bool breathSyncEnabled;
    bool godZoomMode;
};

class ZoomManager {
public:
    std::unordered_map<std::string, AdaptiveZoomSettings> profiles;
    void loadPresets();
    bool applyProfile(const std::string& profileName);
    AdaptiveZoomSettings getCurrentSettings(const std::string& profileName);
};

#endif
