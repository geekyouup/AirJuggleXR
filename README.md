# AirJuggle XR

Native Android XR juggling trainer built with **Kotlin**, **Jetpack Compose for XR**, and **Jetpack SceneCore** — designed for optical see-through XR glasses (such as XREAL Air on Android XR) as well as Android XR headsets.

## Features
- **6 Iconic Juggling Tricks** with deterministic siteswap physics, real gravity arcs, and hand-scoop trajectories:
  1. **3-Ball Cascade** (Beginner · Siteswap `3`)
  2. **Juggler's Tennis** (Beginner · Over-the-top highlighted ball)
  3. **Reverse Cascade** (Intermediate · Outside-in scoops)
  4. **Half-Shower** (Intermediate · Asymmetric high/low arcs)
  5. **Mills Mess** (Advanced · Alternating cross-arm weave & under-arm throws)
  6. **4-Ball Fountain** (Advanced · Asynchronous 2-in-one-hand columns)
- **Step-by-Step Guided Drills**: Filter any trick down to 1-ball, 2-ball, or single-hand stages with tailored coaching tips and common-mistake callouts.
- **Switchable XR Perspectives**:
  - **First-Person POV**: Real-scale arcs and glowing cyan/amber hand rings right in front of your hands so you can juggle along.
  - **3rd-Person Mirror**, **Coach Facing You**, and **Side 45° Depth**, plus live distance, height, and orbit calibration sliders.
- **Slow-Motion & Single-Throw Stepping**: Smooth `0.10x–1.50x` speed slider with `0.25x / 0.50x / 0.75x / 1.00x` presets, Play/Pause, and `-1 / +1` beat stepping.
- **Spatial Rhythm Audio**: Positional `SpatialSoundPool` cues anchored to the virtual Left & Right hand entities in XR Full Space (with stereo-panned fallback in Home Space).
- **Adaptive Home Space & Phone Fallback**: Automatically renders an interactive 2.5D perspective-projected juggling stage when spatial UI isn't active.

## Build & Install
```bash
# Run unit tests
./gradlew :app:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Install onto a connected Android XR device or emulator
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Regenerating 3D Models & Audio Cues
All PBR `.glb` models (`app/src/main/assets/models/`) and mono PCM `.wav` cues (`app/src/main/assets/sounds/`) are generated via:
```bash
python3 tools/generate_assets.py
```
