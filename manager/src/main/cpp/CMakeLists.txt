cmake_minimum_required(VERSION 3.22.1)

project(ax_manager_core)

# ۱. تنظیم مسیر Headerها (بسیار مهم برای شناسایی ax_aim_engine.h و غیره)
include_directories(include)

# ۲. تعریف مسیر ماژول‌های توربو که در build.gradle تعریف شده‌اند
# این مسیر را بر اساس ساختار پوشه خودت تنظیم کن
set(TURBO_DIR ${CMAKE_CURRENT_SOURCE_DIR}/ax_turbo)

# ۳. ساخت ماژول‌های Native (جداگانه طبق ساختار تو)
add_library(emu_speed SHARED ${TURBO_DIR}/EmuTurbo.cpp)
add_library(ram_boost SHARED ${TURBO_DIR}/RamTurbo.cpp)
add_library(cpu_power SHARED ${TURBO_DIR}/CpuTurbo.cpp)
add_library(io_turbo SHARED ${TURBO_DIR}/IoTurbo.cpp)
add_library(net_turbo SHARED ${TURBO_DIR}/NetTurbo.cpp)
add_library(gfx_turbo SHARED ${TURBO_DIR}/GfxTurbo.cpp)
add_library(codm_assist SHARED ${TURBO_DIR}/CodmAssist.cpp)

# ۴. کتابخانه‌های پایه اندروید برای لینک کردن
set(COMMON_LIBS log android dl)

target_link_libraries(emu_speed ${COMMON_LIBS})
target_link_libraries(ram_boost ${COMMON_LIBS})
target_link_libraries(cpu_power ${COMMON_LIBS})
target_link_libraries(io_turbo ${COMMON_LIBS})
target_link_libraries(net_turbo ${COMMON_LIBS})
target_link_libraries(gfx_turbo ${COMMON_LIBS})
target_link_libraries(codm_assist ${COMMON_LIBS})

# ۵. ساخت کتابخانه اصلی (Master Library) که تمام بالاها را در خود دارد
# این همان چیزی است که در اندروید به عنوان یک واحد استفاده می‌شود
add_library(ax_manager_combined SHARED 
    # اینجا فایل‌های اصلی C++ که از تنظیمات استفاده می‌کنند را اضافه کن
    src/main/cpp/aim_engine.cpp 
    src/main/cpp/hitbox_engine.cpp
    src/main/cpp/zoom_engine.cpp
)

target_link_libraries(ax_manager_combined 
    emu_speed 
    ram_boost 
    cpu_power 
    io_turbo 
    net_turbo 
    gfx_turbo 
    codm_assist
    ${COMMON_LIBS}
)

# ۶. بهینه‌سازی برای معماری‌های مختلف (هماهنگ با splits در Gradle)
if(ANDROID_ABI STREQUAL "arm64-v8a")
    message(STATUS "AxManager: Building High-Performance ARM64 Mode")
    target_compile_options(ax_manager_combined PRIVATE -O3 -ffast-math)
endif()
