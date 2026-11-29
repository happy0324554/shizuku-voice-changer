cmake_minimum_required(VERSION 3.22.1)
project("native-audio")

add_library(
    native-audio
    SHARED
    native-audio.cpp
)

find_library(
    log-lib
    log
)

find_library(
    aaudio-lib
    aaudio
)

target_link_libraries(
    native-audio
    ${log-lib}
    ${aaudio-lib}
)