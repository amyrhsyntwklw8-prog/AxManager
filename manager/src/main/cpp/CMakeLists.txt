cmake_minimum_required(VERSION 3.22.1)
project(ax_manager_core)

# ۱. چون CMake داخل پوشه cpp است، مسیر اصلی همان همین‌جاست
set(MAIN_CPP_DIR ${CMAKE_CURRENT_SOURCE_DIR})
set(INCLUDE_DIR ${CMAKE_CURRENT_SOURCE_DIR}/include)

# ۲. معرفی پوشه‌های هدر
include_directories(${MAIN_CPP_DIR} ${INCLUDE_DIR})

# ۳. تعریف ماژول‌های Turbo
add_library(emu_speed SHARED EmuTurbo.cpp)
add_library(ram_boost SHARED RamTurbo.cpp)
add_library(cpu_power SHARED CpuTurbo.cpp)
add_library(io_turbo SHARED IoTurbo.cpp)
add_library(net_turbo SHARED NetTurbo.cpp)
add_library(gfx_turbo SHARED GfxTurbo.cpp)
add_library(codm_assist SHARED CodmAssist.cpp)

# کتابخانه‌های سیستمی
set(COMMON_LIBS log android dl)

# ۴. اعمال بهینه‌سازی‌ها
set(ALL_TURBO_MODULES emu_speed ram_boost cpu_power io_turbo net_turbo gfx_turbo codm_assist)

foreach(module ${ALL_TURBO_MODULES})
    target_link_libraries(${module} ${COMMON_LIBS})
    if(ANDROID_ABI STREQUAL "arm64-v8a")
        target_compile_options(${module} PRIVATE -O3 -ffast-math)
    endif()
endforeach()

# ۵. ایجاد کتابخانه اصلی AxManager (Combined)
add_library(ax_manager_combined SHARED 
    aim_engine.cpp 
    hitbox_engine.cpp
    zoom_engine.cpp
    AdaptiveZoomLib.cpp
    AxDarkGov2Engine.cpp
    axelden_engine.cpp
)

# ۶. لینک کردن کتابخانه اصلی
target_link_libraries(ax_manager_combined 
    ${ALL_TURBO_MODULES} 
    ${COMMON_LIBS}
)

# ۷. اعمال بهینه‌سازی برای کتابخانه اصلی
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(ax_manager_combined PRIVATE -O3 -ffast-math)
endif()
