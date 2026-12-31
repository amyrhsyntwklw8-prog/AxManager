cmake_minimum_required(VERSION 3.22.1)
project(ax_manager_core)

include_directories(include)
set(TURBO_DIR ${CMAKE_CURRENT_SOURCE_DIR}/ax_turbo)

add_library(emu_speed SHARED ${TURBO_DIR}/EmuTurbo.cpp)
add_library(ram_boost SHARED ${TURBO_DIR}/RamTurbo.cpp)
add_library(cpu_power SHARED ${TURBO_DIR}/CpuTurbo.cpp)
add_library(io_turbo SHARED ${TURBO_DIR}/IoTurbo.cpp)
add_library(net_turbo SHARED ${TURBO_DIR}/NetTurbo.cpp)
add_library(gfx_turbo SHARED ${TURBO_DIR}/GfxTurbo.cpp)
add_library(codm_assist SHARED ${TURBO_DIR}/CodmAssist.cpp)

set(COMMON_LIBS log android dl)

target_link_libraries(emu_speed ${COMMON_LIBS})
target_link_libraries(ram_boost ${COMMON_LIBS})
target_link_libraries(cpu_power ${COMMON_LIBS})
target_link_libraries(io_turbo ${COMMON_LIBS})
target_link_libraries(net_turbo ${COMMON_LIBS})
target_link_libraries(gfx_turbo ${COMMON_LIBS})
target_link_libraries(codm_assist ${COMMON_LIBS})

add_library(ax_manager_combined SHARED 
    src/main/cpp/aim_engine.cpp 
    src/main/cpp/hitbox_engine.cpp
    src/main/cpp/zoom_engine.cpp
)

target_link_libraries(ax_manager_combined 
    emu_speed ram_boost cpu_power io_turbo net_turbo gfx_turbo codm_assist ${COMMON_LIBS}
)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_options(ax_manager_combined PRIVATE -O3 -ffast-math)
endif()
