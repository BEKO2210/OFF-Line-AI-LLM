cmake_minimum_required(VERSION 3.22.1)
project("localllm")

# Set C++ standard
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Configure llama.cpp build options
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "llama: build tests" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "llama: build examples" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "llama: build server" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "build shared libs" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "ggml: use OpenMP" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "ggml: use llamafile" FORCE)

# Add llama.cpp subdirectory
add_subdirectory(${CMAKE_SOURCE_DIR}/llama.cpp)

# Create JNI library
add_library(localllm SHARED
    llm_inference.cpp
    jni_bridge.cpp
)

# Link libraries
target_link_libraries(localllm
    llama
    common
    android
    log
)

# Include directories
target_include_directories(localllm PRIVATE
    ${CMAKE_SOURCE_DIR}/llama.cpp/include
    ${CMAKE_SOURCE_DIR}/llama.cpp/common
    ${CMAKE_SOURCE_DIR}/llama.cpp/ggml/include
)

# Compiler flags
target_compile_options(localllm PRIVATE
    -Wall
    -Wextra
    -O3
    -fPIC
)
