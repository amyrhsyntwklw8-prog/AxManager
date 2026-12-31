cmake_minimum_required(VERSION 3.22.1)
project(ax_manager_core)

# فایل‌های هدر هم در پوشه include هستند و هم در مسیر اصلی
include_directories(include .)

# تعریف ماژول‌های Turbo
add_library(emu_speed SHARED EmuTurbo.cpp)
add_library(ram_boost SHARED RamTurbo.cpp)
add_library(cpu_power SHARED CpuTurbo.cpp)
add_library(io_turbo SHARED IoTurbo.cpp)
add_library(net_turbo SHARED NetTurbo.cpp)
add_library(gfx_turbo SHARED GfxTurbo.cpp)
add_library(codm_assist SHARED CodmAssist.cpp)

# کتابخانه‌های سیستمی
set(COMMON_LIBS log android dl)

# اعمال بهینه‌سازی -O3 برای ماژول‌های Turbo
set(ALL_TURBO_MODULES emu_speed ram_boost cpu_power io_turbo net_turbo gfx_turbo codm_assist)

foreach(module ${ALL_TURBO_MODULES})
    target_link_libraries(${module} ${COMMON_LIBS})
    if(ANDROID_ABI STREQUAL "arm64-v8a")
        target_compile_options(${module} PRIVATE -O3 -ffast-math)
    endif()
endforeach()

# ایجاد کتابخانه اصلی (Combined) شامل تمام فایل‌های موتورهای اصلی که در عکس‌ها دیدم
add_library(ax_manager_combined SHARED 
    aim_engine.cpp 
    hitbox_engine.cpp
    zoom_engine.cpp
    AdaptiveZoomLib.cpp
    AxDarkGov2Engine.cpp
    axelden_engine.cpp
)

# لینک کردن کتابخانه اصلی با تمام ماژول‌ها و کتابخانه‌های سیستم
target_link_libraries(ax_manager_combined 
    ${ALL_TURBO_MODULES} 
    ${COMMON_LIBS}
)

# اعمال بهینه‌سازی برای کتابخانه اصلی
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(ax_manager_combined PRIVATE -O3 -ffast-math)
endif()
