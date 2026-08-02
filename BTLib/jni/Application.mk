APP_PLATFORM := android-21
APP_ABI := armeabi-v7a arm64-v8a x86 x86_64
APP_OPTIM := release
APP_CFLAGS := -O3
APP_MODULES := lua lsqlite3 sqlite3 bit marshal luabins
#above, lua really means luajava in the luajava subdirectory
