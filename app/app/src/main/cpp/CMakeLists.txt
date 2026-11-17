cmake_minimum_required(VERSION 3.22.1)

project("sharkadb")

option(SHARK_LITE "Lite edition: no self-shell starter or ADB pairing natives" OFF)

set(CMAKE_CXX_STANDARD 17)

add_compile_options(-Werror=format -fdata-sections -ffunction-sections -fno-exceptions -fno-rtti -fno-threadsafe-statics)

if(NOT SHARK_LITE)
    find_package(boringssl REQUIRED CONFIG)
    find_package(cxx REQUIRED CONFIG)

    add_library(adb SHARED
            adb_pairing.cpp misc.cpp)

    target_link_libraries(adb log boringssl::crypto_static cxx::cxx)

    # Privileged starter: daemonizes app_process as the shell user.
    add_executable(libstarter.so
            starter.cpp misc.cpp selinux.cpp cgroup.cpp)

    target_link_libraries(libstarter.so log cxx::cxx)
endif()
