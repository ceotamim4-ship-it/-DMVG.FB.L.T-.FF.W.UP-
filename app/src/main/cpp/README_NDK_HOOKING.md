# Native C++ DSP & Audio Hooking Guide (NDK / CMake)

All production C++ DSP source files are already included in this folder:

- `CMakeLists.txt` — builds `libtwinspace_dsp.so` linked against `log`, `android`, and `OpenSLES`.
- `audio_dsp_engine.h` / `audio_dsp_engine.cpp` — zero-allocation real-time DSP engine (`Mic Gain 0–20,000`, `Echo Effect 0–20,000`, `Beat Enhancement 0–20,000`, `Bass Boost 0–20,000` 2nd-order Biquad low-shelf filter, `Master Volume 0–50,000`, tanh soft limiter).
- `jni_bridge.cpp` — JNI bridge wired to `com.example.audio.NativeAudioDspBridge`.

## Enabling Native C++ Build in Local Android Studio

When opening this project in Android Studio with **NDK** and **CMake 3.22.1+** installed via SDK Manager, add this block inside `android { ... }` in `app/build.gradle.kts`:

```kotlin
externalNativeBuild {
    cmake {
        path = file("src/main/cpp/CMakeLists.txt")
        version = "3.22.1"
    }
}
```

At runtime, `NativeAudioDspBridge` automatically detects and loads `libtwinspace_dsp.so` if present, and falls back to the bit-identical Kotlin DSP engine inside environments without NDK installed.

## Plugging in BlackBox / Pine / SandHook

`com.example.virtual.VirtualEngineAdapter` decouples multi-instance storage isolation and launching from the UI and Room database. Add JitPack to `settings.gradle.kts` (`maven("https://jitpack.io")`) and bind your preferred rootless virtualization adapter inside `AppContainer`.
