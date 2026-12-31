cmake_minimum_required(VERSION 3.22.1)

project(ax_turbo)

# تعریف کتابخانه‌های اصلی
add_library(emu_speed SHARED EmuTurbo.cpp)
add_library(ram_boost SHARED RamTurbo.cpp)
add_library(cpu_power SHARED CpuTurbo.cpp)
add_library(io_turbo SHARED IoTurbo.cpp)
add_library(net_turbo SHARED NetTurbo.cpp)
add_library(gfx_turbo SHARED GfxTurbo.cpp)
add_library(codm_assist SHARED CodmAssist.cpp)

# تعریف کتابخانه‌های مشترک اندروید
# log: برای چاپ در Logcat
# android: برای دسترسی به سرویس‌های اندروید
# dl: برای دسترسی به dlopen (مخصوص codm_assist)
set(COMMON_LIBS log android)

# لینک کردن کتابخانه‌ها به صورت گروهی و تمیز
target_link_libraries(emu_speed ${COMMON_LIBS})
target_link_libraries(ram_boost ${COMMON_LIBS})
target_link_libraries(cpu_power ${COMMON_LIBS})
target_link_libraries(io_turbo ${COMMON_LIBS})
target_link_libraries(net_turbo ${COMMON_LIBS})
target_link_libraries(gfx_turbo ${COMMON_LIBS})

# برای codm_assist چون احتمالاً با dlopen کار می‌کنی، کتابخانه dl را هم اضافه می‌کنیم
target_link_libraries(codm_assist ${COMMON_LIBS} dl)

# مدیریت پوشه آفلاین برای معماری 64 بیتی (مخصوص گوشی‌های جدید مثل S22+)
if(ANDROID_ABI STREQUAL "arm64-v8a")
    message(STATUS "Configuring Offline Module for ARM64-v8a")
    add_subdirectory(offline)
endif()
