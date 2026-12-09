# Thal Material Identifier

An Android app that suggests what material a surface is made of from a photo.
Take a photo or pick one from the gallery; the app analyses colour, texture
and shine on the device (no internet needed) and ranks the likely materials:
sand, clay/soil, brick, stone, concrete, wood, metal, glass, plastic and fabric.
A built-in Material Library lists each material's properties and a simple
field test to confirm it.

Results are estimates from colour and texture only.

## Install

Download `apk/ThalMaterialIdentifier-v1.0.apk` to an Android phone (Android 8.0+),
open it, and allow "Install unknown apps" when asked.

## Build

Requires JDK 17+ and the Android SDK (platform 35).

```
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`.
The release build is signed with the debug key so it installs directly;
use your own keystore before publishing to the Play Store.
