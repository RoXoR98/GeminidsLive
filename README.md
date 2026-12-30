# Geminids Live

Know exactly where to look tonight — live Geminid meteor shower radar, AR constellation sky compass, and peak-hour forecast for Android.

Configured by default for `19.0302730, 72.8880788` (Mumbai, India · IST), with optional live GPS tracking for the **Dec 13–14** peak night.

## Screenshots

No real device screenshots have been captured yet. Once tested on a physical Android phone, real captures will be placed in `images/`.

| Sky View | Radar Dome | Peak Forecast | Sightings |
| :---: | :---: | :---: | :---: |
| *Pending capture* | *Pending capture* | *Pending capture* | *Pending capture* |

## Features

- **Pinned + Live GPS Tracking**: Starts immediately at `19.0302730°N, 72.8880788°E` and can switch to live device GPS anytime.
- **Real Astronomical Engine (`SkyMath.kt`)**:
  - Calculates Julian Day, GMST, Local Sidereal Time (LST), and equatorial-to-horizontal (`Azimuth` / `Altitude`) coordinates.
  - Tracks the Geminids radiant near **Castor** (`RA 112.0°`, `Dec +33.0°`).
  - Projects six major winter constellations visible from 19.03°N: **Gemini**, **Orion**, **Taurus**, **Auriga**, **Canis Major**, and **Canis Minor**.
  - Computes the **Optimum Viewing Zone** (~42° offset from radiant at comfortable elevation) for the longest visible meteor trails.
- **Two Live Views**:
  - **Sky View (AR Compass)**: Tracks phone orientation using `TYPE_ROTATION_VECTOR` (with accel/mag fallback), displays guide chevrons toward the target, and animates meteor streaks outward from the radiant.
  - **Radar Dome**: Flightradar24-style top-down polar sky map (`0°`, `30°`, `60°`, zenith) with rotating sweep, constellation overlays, and look-direction cone.
- **Peak Night Forecast (Dec 13–14)**: Hourly ZHR chart and time scrubber (`19:00 IST` → `06:00 IST`) plus a `Live Now` toggle.
- **Bortle Light-Pollution Scale**: Adjust darkness (`2–9`, defaulting to `8` for Mumbai) to get realistic expected visible meteor counts per hour.
- **Red Night-Vision Mode**: Preserves dark-adapted vision during outdoor stargazing.
- **Sighting Log & Haptic Lock**: Gentle haptic pulse when aligned within ±12° of target; one-tap logging of timestamp, azimuth, and altitude.

## Design System

1. **Visual Hierarchy**: Full-bleed live sky canvas, one clear headline (`Geminids Live`), one solid primary CTA, secondary controls tucked inside an expandable sheet.
2. **Icons, Not Emojis**: Custom 24×24 outline vector family (`1.5` px stroke, rounded caps & joins) inheriting text color with `48 dp` touch targets.
3. **Color Usage (60-30-10)**: Obsidian neutral surface (`60%`), neutral glass/text/border (`30%`), single star-gold accent `#F5B73B` (`10%`) reserved for CTA, active states, and key data.
4. **8-Point Spacing**: Strictly `8`, `16`, `24`, `32`, `48 dp` tokens with uniform `16 dp` screen margins.
5. **Type Scale**: Four styles (`Title`, `Headline`, `Body`, `Caption`), one typeface, two weights (`400`, `500`), line heights `1.21–1.43`, tabular numerals for telemetry.
6. **Liquid Glass**: Applied to the floating layer only — mostly opaque tint (no background blur; refraction is only approximated), edge-refraction border rim, top specular highlight, concentric radii (`32 dp` sheet, `24 dp` controls, `16 dp` inner), zero drop shadows, solid primary CTA with high contrast.

## Compatibility

| Item | Support |
| :--- | :--- |
| Android | 8.0 (API 26) or newer; targets API 35 |
| Orientation | Portrait |
| Compass / motion sensors | Optional; drag the sky to pan without them |
| GPS | Optional; defaults to the pinned Mumbai coordinates |
| Network | Not required (no internet permission) |
| Time zone | Times are always shown in IST |

Tested on a physical device: NOT VERIFIED.

## Install

Download `GeminidsLive.apk` from [Releases](https://github.com/RoXoR98/GeminidsLive/releases) once the build has attached it (pushing a `v*` tag publishes a release), then allow installation from that source. It is a debug-signed build, so you may need to uninstall an older copy before updating, which erases the sighting log.

## Permissions and Data

| Permission | Why |
| :--- | :--- |
| Fine / coarse location | Optional live GPS position |
| Vibrate | Alignment haptic |

Sightings are stored on the device. Android backup is enabled, so they may be included in your device backup.

## Known Issues

- The forecast is fixed to the 13–14 December 2026 peak.
- "Live Now" more than 48 hours from that peak uses a simulated activity level, so the meteor rates shown are not real.
- Rates are model estimates from radiant altitude and Bortle class; moonlight and weather are not calculated.
- Sensors and GPS are not paused when the app goes to the background.
- Magnetic declination is not corrected.

## Build From Source

Requirements:
- JDK 17+
- Android SDK (`compileSdk 35`, `minSdk 26`)
- Gradle 8.8

```bash
gradle assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

## Repository Structure

```text
GeminidsLive/
├── .github/workflows/android-build.yml   # Automated APK CI build
├── images/                               # Physical device screenshots
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/geminids/live/
│       │   ├── MainActivity.kt
│       │   ├── astronomy/SkyMath.kt
│       │   ├── data/ObservationStore.kt
│       │   ├── sensors/SkySensors.kt
│       │   └── ui/
│       │       ├── components/
│       │       │   ├── HourlyRateChart.kt
│       │       │   ├── LiquidGlass.kt
│       │       │   └── SkyCanvas.kt
│       │       ├── icons/AppIcons.kt
│       │       └── theme/DesignTokens.kt
│       └── res/
│           ├── drawable/ic_launcher.xml
│           └── values/
│               ├── strings.xml
│               └── themes.xml
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── CHANGELOG.md
├── THIRD_PARTY_NOTICES.md
├── LICENSE
└── README.md
```

## License

Copyright (c) 2026 RoXoR98. All rights reserved — see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

Contact: 375729423+RoXoR98@users.noreply.github.com
