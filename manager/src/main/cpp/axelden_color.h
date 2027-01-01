#ifndef AX_GFX_UTILS_H
#define AX_GFX_UTILS_H

/**
 * @brief محاسبه رنگ تنفس (Breathing Effect) بر اساس زمان
 * @param t زمان یا فریم جاری
 * @param r اشاره‌گر به مقدار قرمز
 * @param g اشاره‌گر به مقدار سبز
 * @param b اشاره‌گر به مقدار آبی
 */
static inline void rgb_breathing(int t, int* r, int* g, int* b) {
    int p = t % 360;
    if (p < 120) {
        *r = 255; *g = 180; *b = 255;
    } else if (p < 240) {
        *r = 120; *g = 255; *b = 60;
    } else {
        *r = 0; *g = 255; *b = 60;
    }
}

/**
 * @brief تبدیل رنگ RGB به فرمت 32-bit ARGB
 * @return یک عدد صحیح شامل Alpha, Red, Green, Blue
 */
static inline unsigned int color32(int r, int g, int b) {
    return (0xFFu << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
}

#endif // AX_GFX_UTILS_H
