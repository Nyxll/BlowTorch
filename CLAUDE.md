# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

BTPhoenix is an Android MUD/telnet client. It ships as two branded apps that share one core library:

- **BTPLib** — the shared library module: connection handling, telnet protocol, triggers/aliases/timers, plugin system, Lua scripting bridge, and UI widgets.
- **BTP_Free** — the generic BTPhoenix client app (package `com.innovateanyway.btp.free`), usable with any MUD.
- **BTP_Aard** — an Aardwolf-branded client app (package `com.innovateanyway.btp.aard`).

Despite the Aardwolf-specific `BTP_Aard` flavor, the maintainer (Rick) uses this client for other MUDs generally — treat BTPLib as the MUD-agnostic core, not Aardwolf-specific.

## Build

This is a multi-module Gradle/Android project with a native (NDK/JNI) component that must be built first.

### Prerequisites (see `README.md` / `BUILDING_LUA.txt`)

- Android SDK (any recent version)
- Android NDK — an *older* version, not the latest (the maintainer uses r15c); GCC 4.9 toolchain, hardcoded `gcc-7` host compiler in the build script
- Environment variables:
  - `ANDROID_SDK_ROOT` — SDK path
  - `NDK_HOME` — NDK path
  - `NDK_HOST_CC_TARGET` — `linux-x86_64` / `darwin-x86_64` (host-dependent; not validated on Windows)

### Build order

1. **Build native libraries first**: `./build_ndk_libraries.sh`
   - Builds LuaJIT (`LuaJIT-2.0.5/`) from source for armeabi, armv7-a, mips, x86.
   - Copies the resulting LuaJIT static libs/headers into `BTPLib/jni/luajava/`.
   - Runs `ndk-build` inside `BTPLib/` to compile the JNI extensions in `BTPLib/jni/*` (`luajava`, `sqlite3`, `lsqlite3`, `luabins`, `lmarshal`, `bit`) into `.so`s consumed by BTPLib.
2. **Build the Android app(s) with Gradle**, from the repo root:
   - `./gradlew :BTP_Free:assembleDebug`
   - `./gradlew :BTP_Free:assembleRelease`
   - `./gradlew :BTP_Aard:assembleRelease`

Release builds sign the APK and expect a keystore + password from the environment:
- BTP_Free: `BTPLib/key/btp_privatekey.keystore`, password in `BTP_RELEASE_PASS`
- BTP_Aard: `BTP_Aard/key/signiture_cert`, password in `BTP_AARD_PASS`

Both `BTP_Free/build.gradle` and `BTP_Aard/build.gradle` have a `copyButtonEx` Gradle task that copies Lua source from a **sibling directory outside this repo** (`../../btscripts/button_ex/src/`) into `assets/share/lua/5.1/`. That external `btscripts` checkout must exist alongside this repo for a full app build to succeed.

There is no automated test suite in this repository.

## Architecture (BTPLib)

The client is built around a **background Android `Service`** that owns one or more MUD connections, plus a foreground UI that binds to it over AIDL.

- `service/StellarService.java` — the long-lived Android `Service`. Holds `Connection` objects and proxies commands from the foreground activity to the active connection. Talks to the UI via AIDL callback interfaces (`IConnectionBinder`, `IConnectionBinderCallback`, `ILauncherCallback`, `IWindowCallback`) so the UI can be killed/recreated (e.g. on rotation) without dropping the MUD connection.
- `service/Connection.java` — one telnet/MUD session: socket I/O, telnet option negotiation (`OptionNegotiator`), ANSI/MXP color handling (`Colorizer`), GMCP (`GMCPData`), and dispatch into the trigger/alias/plugin pipeline. This is the largest and most central class in the codebase.
- `launcher/` — connection-list UI and per-MUD connection settings (`Launcher`, `MudConnection`, `LauncherSettings`), parsed from XML via `LauncherSAXParser`.

### Scripting: Lua via LuaJava/LuaJIT

- `script/ScriptData.java` and `service/plugin/Plugin.java` embed Lua scripts as first-class "plugins" per connection, using `org.keplerproject.luajava.LuaState` (LuaJava bridges Java ↔ the native LuaJIT engine built from `jni/luajava`).
- `service/plugin/function/` exposes Java-side functions (`PluginFunction`, `NoteFunction`, `TriggerEnabledFunction`) callable from Lua scripts.
- `service/plugin/settings/` defines the typed settings a plugin can declare and have rendered as UI (`BooleanOption`, `StringOption`, `IntegerOption`, `ColorOption`, `ListOption`, `FileOption`, `CallbackOption`), parsed from XML (`PluginParser`, `QuickPluginParser`, `BasePluginParser`).
- Native JNI extensions under `BTPLib/jni/`: `luajava` (Java↔Lua bridge + bundled LuaJIT `.so`s), `sqlite3`/`lsqlite3` (SQLite + Lua binding), `luabins` (Lua value serialization), `lmarshal`, `bit`. Each has its own `Android.mk`.

### MUD scripting primitives (triggers/aliases/timers/responders)

Match-and-react logic is split into data model + parser + (optional) editor UI per feature, all under `com.innovateanyway.btp`:

- `trigger/` — pattern-based triggers on incoming text (`TriggerData`, `TriggerParser`, editor dialogs).
- `alias/` — command aliases (`AliasData`, `AliasParser`).
- `timer/` — scheduled/recurring actions (`TimerData`, `TimerParser`).
- `speedwalk/` — direction/speedwalk data (`DirectionData`).
- `responder/` — the set of actions a trigger can fire, one subpackage per action type: `color/` (highlighting), `gag/` (suppress a line), `replace/`, `toast/`, `notification/`, `script/` (run Lua), `ack/`. Each subpackage mirrors the same shape: `*Action`/`*Responder` (model), `*Parser`, `*ElementListener` (SAX parsing), and often `*Editor(Dialog)` for the settings UI.
- `settings/` — top-level per-connection configuration load/save (`ConfigurationLoader`, `HyperSAXParser`, `HyperSettings`, `ColorSetSettings`).
- `window/` — terminal text buffer/rendering model (`TextTree`, `WindowToken`, status groups).
- `button/` — configurable on-screen action buttons (AIDL: `SlickButtonData`).

Most persisted data (triggers, aliases, timers, plugin settings, connection settings) is XML, loaded via hand-written SAX `ElementListener`/`*Parser` pairs rather than a shared serialization framework — when adding a new persisted field, follow the existing parser/element-listener pattern for that feature rather than introducing a new approach.

### App modules (BTP_Free / BTP_Aard)

Each app module is thin: an `AndroidManifest.xml`, a `Launcher` activity subclass (`FreeLauncher`, `AardLauncher`), resources/branding, and default settings XML (`res/raw/default_settings*.xml`). Nearly all behavior lives in BTPLib; app modules mainly differ in branding, package name, and signing config. When fixing a bug, check whether it belongs in BTPLib (shared) before duplicating a fix into both app modules.
