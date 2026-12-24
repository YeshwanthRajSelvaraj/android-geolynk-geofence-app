# GeoLynk

Plot a location and observe boundary transitions through Android geofencing.

[Download debug APKs](https://github.com/YeshwanthRajSelvaraj/android-geolynk-geofence-app/releases/tag/debug-1) &middot; [Architecture](#end-to-end-architecture) &middot; [Tech stack](#tech-stack) &middot; [Build and install](#build-and-install)

## End-to-End Architecture

A geofence is a virtual boundary around coordinates. Entry and exit events depend on location services and background permissions.

```mermaid
flowchart LR
    subgraph UI["Presentation Layer"]
        Map["MapView & Telemetry"]
        Act["Quick Actions & Geofence UI"]
    end
    subgraph Loc["Location & Geofencing"]
        LH["LocationHelper (FusedLocation)"]
        GM["GeofenceManager"]
        GR["GeofenceReceiver"]
    end
    subgraph Sys["Alerts"]
        Notif["NotificationCompat Channel"]
    end
    Act --> LH --> Map
    Act --> GM -->|Boundary Cross| GR --> Notif
```

## Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Kotlin |
| **UI Framework** | XML + Material Components + MapView |
| **Core APIs & Libraries** | FusedLocationProviderClient, GeofencingClient, BroadcastReceiver, NotificationCompat |
| **Build System** | Gradle Kotlin DSL + JDK 21 |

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


## Build and Install

Use **JDK 21**, Android Studio, and an Android SDK with the target platform installed. Gradle downloads dependencies automatically on the first build, and no API key is required for the default build.

| Module | Application ID | Minimum API | Compile API | Source |
|---|---|---|---|---|
| `app` | `com.yesh.gpsapp` | 24 | 36.1 | [Kotlin](app/src/main/java) |

```sh
git clone https://github.com/YeshwanthRajSelvaraj/android-geolynk-geofence-app.git
cd android-geolynk-geofence-app
./gradlew assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `gradlew.bat` instead of `./gradlew`. Connect a physical device or boot an emulator before running `adb`.

## End-to-End Verification

Supply a test GPS point, place a boundary and move across it using emulator controls. Check notification permissions before interpreting a missing alert. Location updates can be delayed.

### Verification Checklist

- Record the Android API level, granted runtime permissions, test inputs, expected outcome, and observed behavior.
- Restart the activity or process to confirm state persistence where applicable.
- Distinguish denied permissions or unavailable emulator sensors from application logic errors.

Debug builds are provided for local testing and verification.

---

If you find this project useful, please consider giving it a ⭐ star!
