#!/bin/bash
# Cross-compiles vendored LuaJIT 2.1 (openresty/luajit2) for Android using
# NDK 28's unified LLVM/clang toolchain, then runs ndk-build for the rest of
# BTPLib's JNI extensions (sqlite3, lsqlite3, luabins, lmarshal, bit).
#
# Requires (env vars, or edit the defaults below):
#   NDK_HOME          - Android NDK root (unified clang toolchain, r19+)
#   W64DEVKIT_HOME     - portable 64-bit MinGW toolchain (github.com/skeeto/w64devkit)
#                         used as HOST_CC for the arm64-v8a/x86_64 host-tool bootstrap
#   W64DEVKIT_X86_HOME - portable 32-bit MinGW toolchain (w64devkit "x86" release)
#                         used as HOST_CC for the armeabi-v7a/x86 host-tool bootstrap
#                         (LuaJIT's host bootstrap tools, minilua/buildvm, must match
#                         the target's pointer width, so 32-bit targets need a 32-bit
#                         host compiler - mixing 32/64-bit tools on PATH makes the
#                         32-bit gcc pick up the 64-bit kit's `as`/`ld` and fail)
set -e

# NOTE: these must be POSIX-style paths (/c/Users/...), not Windows-style
# (C:/Users/...) - a Windows drive letter breaks bash's ':'-separated PATH.
NDK="${NDK_HOME:-/c/Users/Rick/AppData/Local/Android/Sdk/ndk/28.2.13676358}"
W64="${W64DEVKIT_HOME:-/c/Users/Rick/tools/w64devkit}"
W64_X86="${W64DEVKIT_X86_HOME:-/c/Users/Rick/tools/w64devkit-x86/w64devkit}"
NDKBIN="$NDK/toolchains/llvm/prebuilt/windows-x86_64/bin"
NDKAPI=21

LUAJIT="LuaJIT-2.1"

echo "**********************************************"
echo "********* Cleaning prior builds. *************"
echo "**********************************************"
cd BTPLib
rm -f ./jni/luajava/luaconf.h ./jni/luajava/lualib.h ./jni/luajava/luajit.h \
      ./jni/luajava/lua.h ./jni/luajava/lauxlib.h
rm -f ./jni/luajava/libluajit-*.a ./jni/luajava/libluajit-*.so
cd ..

# build_one_arch <abi> <triple-prefix> <clang-target-triple> <host-kit-bin>
build_one_arch() {
	ABI="$1"
	CROSS_PREFIX="$2"
	CLANG_TARGET="$3"
	HOSTBIN="$4"

	echo "**********************************************"
	echo "*********  Building LuaJIT: $ABI"
	echo "**********************************************"
	export PATH="$HOSTBIN:$NDKBIN:/usr/bin"
	cd ./$LUAJIT/src
	make clean >/dev/null 2>&1 || true
	make -j4 \
		CROSS="$NDKBIN/$CROSS_PREFIX" \
		STATIC_CC="$NDKBIN/$CLANG_TARGET -fPIC" \
		DYNAMIC_CC="$NDKBIN/$CLANG_TARGET -fPIC" \
		TARGET_LD="$NDKBIN/$CLANG_TARGET" \
		TARGET_AR="$NDKBIN/llvm-ar rcus" \
		TARGET_STRIP="$NDKBIN/llvm-strip" \
		TARGET_SYS=Linux
	mv libluajit.a libluajit-$ABI.a
	mv libluajit.so libluajit-$ABI.so
	cd ../..
}

echo "**********************************************"
echo "*************  STARTING BUILD ****************"
echo "**********************************************"

# 64-bit targets: host bootstrap tools (minilua/buildvm) match the 64-bit host, use the 64-bit kit.
build_one_arch arm64-v8a    aarch64-linux-android-        aarch64-linux-android$NDKAPI-clang    "$W64/bin"
build_one_arch x86_64       x86_64-linux-android-         x86_64-linux-android$NDKAPI-clang     "$W64/bin"

# 32-bit targets: host bootstrap tools must also be 32-bit, use the x86 kit exclusively.
build_one_arch armeabi-v7a  armv7a-linux-androideabi-     armv7a-linux-androideabi$NDKAPI-clang "$W64_X86/bin"
build_one_arch x86          i686-linux-android-           i686-linux-android$NDKAPI-clang       "$W64_X86/bin"

echo "Copying $LUAJIT output to LuaJava jni project in BTPLib"
for ABI in arm64-v8a x86_64 armeabi-v7a x86; do
	cp $LUAJIT/src/libluajit-$ABI.a  BTPLib/jni/luajava/libluajit-$ABI.a
	cp $LUAJIT/src/libluajit-$ABI.so BTPLib/jni/luajava/libluajit-$ABI.so
done

echo "Copying $LUAJIT source headers to LuaJava jni project in BTPLib"
cp $LUAJIT/src/lauxlib.h  BTPLib/jni/luajava/lauxlib.h
cp $LUAJIT/src/lua.h      BTPLib/jni/luajava/lua.h
cp $LUAJIT/src/luaconf.h  BTPLib/jni/luajava/luaconf.h
cp $LUAJIT/src/luajit.h   BTPLib/jni/luajava/luajit.h
cp $LUAJIT/src/lualib.h   BTPLib/jni/luajava/lualib.h

echo "************************************************"
echo "********** STARTING ANDROID NDK BUILD **********"
echo "************************************************"
export PATH="$W64/bin:$NDKBIN:/usr/bin"
cd BTPLib
"$NDK/ndk-build.cmd"

# the libraries should all be nicely packaged into the libs folder in the BTPLib project.
