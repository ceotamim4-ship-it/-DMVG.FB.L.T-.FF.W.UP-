cmake_minimum_required(VERSION 3.22.1)
project("twinspace_dsp" LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    twinspace_dsp
    SHARED
    audio_dsp_engine.cpp
    jni_bridge.cpp
    native-audio-booster.cpp
)

target_include_directories(
    twinspace_dsp
    PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

find_library(log-lib log)
find_library(android-lib android)
find_library(opensles-lib OpenSLES)

target_link_libraries(
    twinspace_dsp
    ${log-lib}
    ${android-lib}
    ${opensles-lib}
)
