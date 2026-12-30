cmake_minimum_required(VERSION 3.22.1)
project(offvox_jni LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(TINYASR_INCLUDE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../tinyasr/include")
set(TINYASR_LIB_PATH "${CMAKE_CURRENT_SOURCE_DIR}/libs/${ANDROID_ABI}/libtinyasr.a")

if(NOT EXISTS "${TINYASR_LIB_PATH}")
    message(FATAL_ERROR "Missing prebuilt TinyASR library for ${ANDROID_ABI}: ${TINYASR_LIB_PATH}")
endif()

add_library(tinyasr STATIC IMPORTED)
set_target_properties(tinyasr PROPERTIES
    IMPORTED_LOCATION "${TINYASR_LIB_PATH}"
)

add_library(offvox_jni SHARED
    offvox_jni.cpp
)

target_include_directories(offvox_jni PRIVATE
    "${TINYASR_INCLUDE_DIR}"
)

# 16 KB ELF page alignment required for Android 15+ / Google Play compliance
target_link_options(offvox_jni PRIVATE
    "-Wl,-z,max-page-size=16384"
)

find_library(log-lib log)

target_link_libraries(offvox_jni PRIVATE
    tinyasr
    ${log-lib}
    m
    dl
    c
)
