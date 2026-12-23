# GeoLynk

Plot a location and observe boundary transitions through Android geofencing.

[Download debug APKs](https://github.com/YeshwanthRajSelvaraj/geolynk-android-app/releases/tag/debug-1) &middot; [Build instructions](#build-and-install) &middot; [End-to-end verification](#end-to-end-verification)

## End-to-End Architecture

A geofence is a virtual boundary around coordinates. Entry and exit events depend on location services and background permissions.

```mermaid
flowchart TD
    A["Map and permissions"] -->|User Input / Trigger| B["LocationHelper and GeofenceManager"]
    B -->|Validation & Processing| C["GeofenceReceiver"]
    C -->|Persistence / System Output| D["Map updates and notifications"]
    classDef input fill:#dbeafe,stroke:#2563eb,color:#172554
    classDef core fill:#f1f5f9,stroke:#475569,color:#0f172a
    classDef result fill:#ccfbf1,stroke:#0f766e,color:#134e4a
    class A input
    class B,C core
    class D result
```

## Annotated UI Walkthrough

Each numbered red circle highlights the interactive component and its role in the end-to-end flow.
| Annotated Screen | Result State |
|---|---|
| ![GPSApp annotated](docs/GPSApp-annotated.png) | Verified on Android 14 emulator |

| Step | Component | Behavior |
|---|---|---|
| **1** | Live Telemetry | Displays current coordinates, accuracy, and last-updated timestamp. |
| **2** | Interactive Map | Visualizes current device position and configured geofence boundaries. |
| **3** | Quick Actions | Triggers one-tap location fetch, geofence creation, and settings. |
| **4** | Start Tracking | Starts or stops continuous FusedLocationProvider updates. |


## Build and install

Use JDK 21, Android Studio and an Android SDK. Install the SDK platform listed below, accept its licenses and set ANDROID_HOME. Gradle downloads dependencies on the first build. No API key is required for the default build.

| Module | Application ID | Minimum API | Compile API | Source |
|---|---|---|---|---|
| app | `com.yesh.gpsapp` | 24 | 36.1 | [Kotlin](app/src/main/java) |

```sh
git clone https://github.com/YeshwanthRajSelvaraj/geolynk-android-app.git
cd geolynk-android-app
./gradlew assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows use `gradlew.bat` instead of `./gradlew`. Connect one test device or boot an emulator before running adb. Locally generated debug keys can differ from the release key. Uninstalling a mismatched build removes its local data.

## End-to-End Verification

Supply a test GPS point, place a boundary and move across it using emulator controls. Check notification permissions before interpreting a missing alert. Location updates can be delayed.

### Verification Checklist

Record the Android API level, granted permissions, test inputs, expected result, and observed result. Repeat after restarting the activity to confirm state persistence. Distinguish a denied permission or unavailable sensor from a logic error. Gradle reports `NO-SOURCE` when a module has no unit tests.

Debug builds are provided for local testing and verification.
