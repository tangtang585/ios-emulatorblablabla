cmake_minimum_required(VERSION 3.20)
project(kestrel_kernel_core LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

add_library(kestrel_kernel STATIC src/kernel.cpp)
target_include_directories(kestrel_kernel PUBLIC include)
target_compile_options(kestrel_kernel PRIVATE -Wall -Wextra -Wpedantic)

add_executable(kestrel_smoke tests/kernel_smoke.cpp)
target_link_libraries(kestrel_smoke PRIVATE kestrel_kernel)

enable_testing()
add_test(NAME kestrel_smoke COMMAND kestrel_smoke)
