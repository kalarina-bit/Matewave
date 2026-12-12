cmake_minimum_required(VERSION 3.22.1)
project(matewave_stockfish CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
if(NOT CMAKE_BUILD_TYPE)
    set(CMAKE_BUILD_TYPE Release)
endif()

file(GLOB SF_SOURCES CONFIGURE_DEPENDS
    ${CMAKE_CURRENT_SOURCE_DIR}/stockfish/*.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/stockfish/nnue/*.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/stockfish/nnue/features/*.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/stockfish/syzygy/*.cpp
)

add_library(stockfish SHARED stockfish_bridge.cpp ${SF_SOURCES})

# Stockfish's main() becomes a function the bridge calls on its own thread.
set_source_files_properties(${CMAKE_CURRENT_SOURCE_DIR}/stockfish/main.cpp
    PROPERTIES COMPILE_DEFINITIONS "main=sf_main")

# No network file is shipped: the engine uses its classical evaluation.
target_compile_definitions(stockfish PRIVATE NDEBUG NNUE_EMBEDDING_OFF USE_PTHREADS)

if(ANDROID_ABI STREQUAL "arm64-v8a")
    target_compile_definitions(stockfish PRIVATE IS_64BIT USE_POPCNT USE_NEON=8)
elseif(ANDROID_ABI STREQUAL "armeabi-v7a")
    target_compile_definitions(stockfish PRIVATE USE_POPCNT USE_NEON=7)
    target_compile_options(stockfish PRIVATE -mfpu=neon)
elseif(ANDROID_ABI STREQUAL "x86_64")
    target_compile_definitions(stockfish PRIVATE IS_64BIT USE_POPCNT USE_SSE41 USE_SSSE3 USE_SSE2)
    target_compile_options(stockfish PRIVATE -msse4.1 -mssse3 -mpopcnt)
elseif(CMAKE_SIZEOF_VOID_P EQUAL 8)
    target_compile_definitions(stockfish PRIVATE IS_64BIT)
endif()

target_compile_options(stockfish PRIVATE
    -O3
    -fno-strict-aliasing
    -Wno-deprecated-declarations
    # Reproducible builds: no build paths in the library.
    -ffile-prefix-map=${CMAKE_CURRENT_SOURCE_DIR}=.
)

target_link_options(stockfish PRIVATE
    -Wl,--build-id=none
    -Wl,-z,max-page-size=16384
)

if(ANDROID)
    target_link_libraries(stockfish PRIVATE atomic)
else()
    find_package(Threads REQUIRED)
    target_link_libraries(stockfish PRIVATE Threads::Threads)
endif()
