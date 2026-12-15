cmake_minimum_required(VERSION 3.22.1)
project(kestrel_android LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

get_filename_component(REPO_ROOT "${CMAKE_CURRENT_LIST_DIR}/../../../.." ABSOLUTE)

add_library(kestrel_android SHARED
    jni_bridge.cpp
    "${REPO_ROOT}/native/kestrel/src/kernel.cpp"
)

target_include_directories(kestrel_android PRIVATE
    "${REPO_ROOT}/native/kestrel/include"
)

target_compile_options(kestrel_android PRIVATE -Wall -Wextra -Wpedantic)
find_library(android_log log)
target_link_libraries(kestrel_android PRIVATE ${android_log})
