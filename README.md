# GlassLauncher

A minimalist Persian RTL Android home-screen launcher with a signature liquid-glass orb.

## Project direction
- Preserve the original centered glass-orb identity.
- Build a real Android launcher using Kotlin and Jetpack Compose.
- Keep the web prototype as a visual reference; native Android owns app discovery and launching.
- Build debug APKs automatically with GitHub Actions.

## Current status
This is the native foundation (first milestone), not a finished premium launcher. App discovery and launching are implemented; widgets, icon packs, folders, gestures, weather and advanced customization are planned follow-up milestones.

## Build
GitHub Actions runs `assembleDebug` on pushes and pull requests. The APK is uploaded as a workflow artifact.
