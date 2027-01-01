cmake_minimum_required(VERSION 3.22.1)
project(ax_manager_core)

# ۱. تعیین مسیرهای دقیق بر اساس ساختار جدید شما
set(MAIN_CPP_DIR ${CMAKE_CURRENT_SOURCE_DIR}/src/main/cpp)
set(INCLUDE_DIR ${CMAKE_CURRENT_SOURCE_DIR}/src/main/cpp/include)

# ۲. معرفی پوشه‌های هدر به کامپایلر
# ما هم پوشه cpp را معرفی می‌کنیم (چون هدرهای اصلی آنجا هستند)
# و هم پوشه include را (برای فایل‌های کمکی)
include_directories(${MAIN_CPP_DIR} ${INCLUDE_DIR})

# ۳. تعریف ماژول‌های Turbo
add_library(emu_speed SHARED ${MAIN_CPP_DIR}/EmuTurbo.cpp)
add_library(ram_boost SHARED ${MAIN_CPP_DIR}/RamTurbo.cpp)
add_library(cpu_power SHARED ${MAIN_CPP_DIR}/CpuTurbo.cpp)
add_library(io_turbo SHARED ${MAIN_CPP_DIR}/IoTurbo.cpp)
add_library(net_turbo SHARED ${MAIN_CPP_DIR}/NetTurbo.cpp)
add_library(gfx_turbo SHARED ${MAIN_CPP_DIR}/GfxTurbo.cpp)
add_library(codm_assist SHARED ${MAIN_CPP_DIR}/CodmAssist.cpp)

# کتابخانه‌های سیستمی اندروید
set(COMMON_LIBS log android dl)

# ۴. اعمال بهینه‌سازی‌ها برای ماژول‌های Turbo
set(ALL_TURBO_MODULES emu_speed ram_boost cpu_power io_turbo net_turbo gfx_turbo codm_assist)

foreach(module ${ALL_TURBO_MODULES})
    target_link_libraries(${module} ${COMMON_LIBS})
    if(ANDROID_ABI STREQUAL "arm64-v8a")
        target_compile_options(${module} PRIVATE -O3 -ffast-math)
    endif()
endforeach()

# ۵. ایجاد کتابخانه اصلی AxManager (Combined)
# اینجا از تمام فایل‌های .cpp که در پوشه cpp هستند استفاده می‌کنیم
add_library(ax_manager_combined SHARED 
    ${MAIN_CPP_DIR}/aim_engine.cpp 
    ${MAIN_CPP_DIR}/hitbox_engine.cpp
    ${MAIN_CPP_DIR}/zoom_engine.cpp
    ${MAIN_CPP_DIR}/AdaptiveZoomLib.cpp
    ${MAIN_CPP_DIR}/AxDarkGov2Engine.cpp
    ${MAIN_CPP_DIR}/axelden_engine.cpp
)

# ۶. لینک کردن کتابخانه اصلی با تمام ماژول‌ها و کتابخانه‌های سیستم
target_link_libraries(ax_manager_combined 
    ${ALL_TURBO_MODULES} 
    ${COMMON_LIBS}
)

# ۷. اعمال بهینه‌سازی برای کتابخانه اصلی
if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(ax_manager_combined PRIVATE -O3 -ffast-math)
endif()
