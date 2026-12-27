# Install script for directory: D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/native/uvc/src/backend_libuvc/libuvc

# Set the install prefix
if(NOT DEFINED CMAKE_INSTALL_PREFIX)
  set(CMAKE_INSTALL_PREFIX "C:/Program Files (x86)/flutter_ffi_uvc_library")
endif()
string(REGEX REPLACE "/$" "" CMAKE_INSTALL_PREFIX "${CMAKE_INSTALL_PREFIX}")

# Set the install configuration name.
if(NOT DEFINED CMAKE_INSTALL_CONFIG_NAME)
  if(BUILD_TYPE)
    string(REGEX REPLACE "^[^A-Za-z0-9_]+" ""
           CMAKE_INSTALL_CONFIG_NAME "${BUILD_TYPE}")
  else()
    set(CMAKE_INSTALL_CONFIG_NAME "RelWithDebInfo")
  endif()
  message(STATUS "Install configuration: \"${CMAKE_INSTALL_CONFIG_NAME}\"")
endif()

# Set the component getting installed.
if(NOT CMAKE_INSTALL_COMPONENT)
  if(COMPONENT)
    message(STATUS "Install component: \"${COMPONENT}\"")
    set(CMAKE_INSTALL_COMPONENT "${COMPONENT}")
  else()
    set(CMAKE_INSTALL_COMPONENT)
  endif()
endif()

# Install shared libraries without execute permission?
if(NOT DEFINED CMAKE_INSTALL_SO_NO_EXE)
  set(CMAKE_INSTALL_SO_NO_EXE "0")
endif()

# Is this installation the result of a crosscompile?
if(NOT DEFINED CMAKE_CROSSCOMPILING)
  set(CMAKE_CROSSCOMPILING "TRUE")
endif()

# Set default install directory permissions.
if(NOT DEFINED CMAKE_OBJDUMP)
  set(CMAKE_OBJDUMP "C:/AndroidSDK/ndk/26.3.11579264/toolchains/llvm/prebuilt/windows-x86_64/bin/llvm-objdump.exe")
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib" TYPE STATIC_LIBRARY FILES "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/libuvc.a")
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/include/libuvc" TYPE FILE FILES
    "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/native/uvc/src/backend_libuvc/libuvc/include/libuvc/libuvc.h"
    "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/include/libuvc/libuvc_config.h"
    )
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  if(EXISTS "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc/libuvcTargets.cmake")
    file(DIFFERENT EXPORT_FILE_CHANGED FILES
         "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc/libuvcTargets.cmake"
         "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/CMakeFiles/Export/lib/cmake/libuvc/libuvcTargets.cmake")
    if(EXPORT_FILE_CHANGED)
      file(GLOB OLD_CONFIG_FILES "$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc/libuvcTargets-*.cmake")
      if(OLD_CONFIG_FILES)
        message(STATUS "Old export file \"$ENV{DESTDIR}${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc/libuvcTargets.cmake\" will be replaced.  Removing files [${OLD_CONFIG_FILES}].")
        file(REMOVE ${OLD_CONFIG_FILES})
      endif()
    endif()
  endif()
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc" TYPE FILE FILES "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/CMakeFiles/Export/lib/cmake/libuvc/libuvcTargets.cmake")
  if("${CMAKE_INSTALL_CONFIG_NAME}" MATCHES "^([Rr][Ee][Ll][Ww][Ii][Tt][Hh][Dd][Ee][Bb][Ii][Nn][Ff][Oo])$")
    file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc" TYPE FILE FILES "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/CMakeFiles/Export/lib/cmake/libuvc/libuvcTargets-relwithdebinfo.cmake")
  endif()
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc" TYPE FILE FILES
    "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/native/uvc/src/backend_libuvc/libuvc/cmake/FindLibUSB.cmake"
    "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/native/uvc/src/backend_libuvc/libuvc/cmake/FindJpegPkg.cmake"
    )
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc" TYPE FILE FILES "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/libuvcConfigVersion.cmake")
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/pkgconfig" TYPE FILE FILES "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/composeApp/.cxx/RelWithDebInfo/1n5o732o/arm64-v8a/backend_libuvc/libuvc/libuvc.pc")
endif()

if("x${CMAKE_INSTALL_COMPONENT}x" STREQUAL "xUnspecifiedx" OR NOT CMAKE_INSTALL_COMPONENT)
  file(INSTALL DESTINATION "${CMAKE_INSTALL_PREFIX}/lib/cmake/libuvc" TYPE FILE FILES "D:/Baishakhee/Car_Presence_Detection_KMP_Vehicle_Labels/CarPresenceKMP/native/uvc/src/backend_libuvc/libuvc/libuvcConfig.cmake")
endif()

