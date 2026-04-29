cmake_minimum_required(VERSION 3.22.1)
project(particle)

# ###########################
# 公共依赖
# ###########################
find_library(log-lib log)
find_library(gles-lib GLESv3)
find_library(android-lib android)
find_library(jnigraphics-lib jnigraphics)

# ###########################
# 第一个库：emptyworld
# ###########################
add_library(
        emptyworld
        SHARED
        emptyworld.cpp
)

target_link_libraries(
        emptyworld
        ${log-lib}
        ${gles-lib}
        ${android-lib}
        ${jnigraphics-lib}
        -latomic
        -lm
)

# ###########################
# 第二个库：cyberspace
# ###########################
add_library(
        cyberspace
        SHARED
        cyberspace.cpp
)

target_link_libraries(
        cyberspace
        ${log-lib}
        ${gles-lib}
        ${android-lib}
        ${jnigraphics-lib}
        -latomic
        -lm
)

# ###########################
# 第3个库：2030
# ###########################
add_library(
        2030
        SHARED
        2030.cpp
)

target_link_libraries(
        2030
        ${log-lib}
        ${gles-lib}
        ${android-lib}
        ${jnigraphics-lib}
        -latomic
        -lm
)

# ###########################
# 第4个库：mario
# ###########################
add_library(
        mario
        SHARED
        mario.cpp
)

target_link_libraries(
        mario
        ${log-lib}
        ${gles-lib}
        ${android-lib}
        ${jnigraphics-lib}
        -latomic
        -lm
)

# ###########################
# 第5个库：ElectricHydraulics
# ###########################
add_library(
        ElectricHydraulics
        SHARED
        ElectricHydraulics.cpp
)

target_link_libraries(
        ElectricHydraulics
        ${log-lib}
        ${gles-lib}
        ${android-lib}
        ${jnigraphics-lib}
        -latomic
        -lm
)

# ###########################
# 第6个库：Game
# ###########################
add_library(
        Game
        SHARED
        Game.cpp
)

target_link_libraries(
        Game
        ${log-lib}
        ${gles-lib}
        ${android-lib}
        ${jnigraphics-lib}
        -latomic
        -lm
)

# ###########################
# 第7个库：AhoCorasick
# ###########################

set(C_FLAGS "-Werror=format -fdata-sections -ffunction-sections -fno-exceptions -fno-rtti -fno-threadsafe-statics")
set(LINKER_FLAGS "-Wl,--hash-style=both -Wl,--build-id=none")

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    message("Builing Release...")

    set(C_FLAGS "${C_FLAGS} -O2 -fvisibility=hidden -fvisibility-inlines-hidden")
    set(LINKER_FLAGS "${LINKER_FLAGS} -Wl,-exclude-libs,ALL -Wl,--gc-sections")
else()
    message("Builing Debug...")

    add_definitions(-DDEBUG)
endif ()

set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} ${C_FLAGS}")
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} ${C_FLAGS}")

set(CMAKE_SHARED_LINKER_FLAGS "${CMAKE_SHARED_LINKER_FLAGS} ${LINKER_FLAGS}")
set(CMAKE_MODULE_LINKER_FLAGS "${CMAKE_MODULE_LINKER_FLAGS} ${LINKER_FLAGS}")

add_library(am SHARED
        AhoCorasick.cpp
        io_github_muntashirakon_algo_AhoCorasick.cpp
        io_github_muntashirakon_AppManager_utils_CpuUtils.cpp
        io_github_muntashirakon_compat_system_OsCompat.cpp)

target_link_libraries(am ${log-lib})

if (NOT CMAKE_BUILD_TYPE STREQUAL "Debug")
    add_custom_command(TARGET am POST_BUILD
            COMMAND ${CMAKE_STRIP} --remove-section=.comment "${CMAKE_LIBRARY_OUTPUT_DIRECTORY}/libam.so")
endif ()