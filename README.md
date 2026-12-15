# Edge

<p align="center">Turn your phone's screen edges into configurable gesture zones.</p>

<p align="center">
  <img src="https://github.com/FaHadiiii/edge/actions/workflows/android.yml/badge.svg" alt="Android CI" />
  <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" />
  <img src="https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white" alt="Android 8.0+" />
</p>

Edge is a small, framework-only Android app built around screen-edge gestures. It started as a workaround for a phone with broken physical volume buttons and grew into a configurable gesture and minimal-home-screen toolkit.

## Features

- **Four edge zones** — both screen edges are split into top and bottom zones. Each zone has a **slide** action (Volume, Brightness, None) and a **double-tap** action (Action panel, Auto-scroll, Back, Home, Recents, Notifications, Close panel, None). Single taps and horizontal back-swipes are ignored.
- **Edge zone map** — the Accessibility tab shows the four zones directly on the screen edges. Tapping a zone opens an anchored popover with slide/tap chips; unset zones show a diagonal hatch.
- **Action panel** — a compact vertical column of square 1:1 icon buttons. It has 8 configurable slots, skips empty slots, and shows only the configured actions (auto-scroll play/stop, scroll up/down, speed +/−, back, home, recents, notifications, close).
- **Auto-scroll** — dispatches scroll gestures through an AccessibilityService, with a 600 ms–10 s interval. Adjustable from the Settings slider or the panel's speed buttons.
- **Brightness** — system brightness control on a slide zone, with a `WRITE_SETTINGS` grant.
- **App icon shortcuts** — replace colorful home-screen icons with dark tiles and white glyphs using pinned shortcuts.
- **Clock widget** — a 2×1 transparent dot-matrix clock rendered as a bitmap, with a decorative weather glyph.
- **Design** — neutral grey surfaces, square corners, LED Dot-Matrix typography, and a selectable accent color.

## Permissions and setup

| Capability | Permission / service | Why |
| --- | --- | --- |
| Edge strips, action panel, HUD | `SYSTEM_ALERT_WINDOW` | Draw overlay strips and HUD over other apps |
| Brightness slide | `WRITE_SETTINGS` | Write the system brightness setting |
| Auto-scroll and global actions | `EdgeAccessibilityService` (Accessibility) | Dispatch scroll gestures; Back/Home/Recents/Notifications |
| Persistent gesture service | `FOREGROUND_SERVICE` (+ special use) | Keep gestures alive in a foreground service |
| Foreground notification | `POST_NOTIFICATIONS` | Show the service notification |
| Widget minute ticks | `SCHEDULE_EXACT_ALARM` | Refresh the clock at minute boundaries |
| Restore after reboot | `RECEIVE_BOOT_COMPLETED` | Re-arm the service and widget at boot |

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell appops set app.edge.dev SYSTEM_ALERT_WINDOW allow
adb shell appops set app.edge.dev WRITE_SETTINGS allow

# Enable the accessibility service (append with ':' if other services are enabled)
adb shell settings put secure enabled_accessibility_services app.edge.dev/app.edge.dev.EdgeAccessibilityService
adb shell settings put secure accessibility_enabled 1
```

The in-app **Settings** screen shows the permission status and opens the relevant settings pages. Tap **START** in the map footer to run the overlay service.

## Build

Requirements: JDK 17+, Android SDK 35 (platform + build-tools 35.0.0). The Gradle wrapper is included.

```sh
./gradlew :app:assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
```

Open the repository root in Android Studio to sync and run. GitHub Actions runs the same debug build on pushes and pull requests.

## Project structure

```text
app/src/main/
  AndroidManifest.xml
  java/app/edge/dev/
    MainActivity.java             app shell, tabs, settings, zone popovers
    EdgeService.java        overlay strips, HUD, panel, brightness, auto-scroll
    EdgeAccessibilityService.java gesture dispatch + global actions
    ClockWidget.java              2×1 bitmap clock widget
    BootReceiver.java             re-arms service and widget after boot
    ZoneMapView.java              edge-zone map with striped unset zones
    HudView.java                  volume/brightness HUD
    IconRenderer.java             dark-tile glyph icon renderer
    Zones.java                    zone/panel action constants and defaults
    Prefs.java                    SharedPreferences keys and accessors
    Ui.java                       dot-matrix typeface helper
  res/
    drawable/  font/  layout/  values/  xml/
design/                           source SVG marks and weather glyphs
docs/ARCHITECTURE.md
third_party/led-dot-matrix/       bundled font notice
.github/workflows/android.yml     CI debug build
```

## Configuration

Defaults, all editable from the Accessibility tab:

| Zone | Slide | Double tap |
| --- | --- | --- |
| Top left | None | None |
| Top right | None | Action panel |
| Bottom left | Brightness | None |
| Bottom right | Volume | None |

- **Slides** adjust media volume or system brightness with a direction lock (12 dp dead zone, horizontal back-swipes cancelled).
- **Double taps** are detected within 350 ms per zone.
- **Action panel**: open `Settings → Configure panel` to assign each of the 8 slots; empty slots are skipped.
- **Auto-scroll**: `Settings → Auto-scroll speed` or the panel's speed +/− buttons; the interval runs from 600 ms to 10,000 ms.
- **Accent color**: a swatch grid in Settings; the UI, HUD, tabs, and panel follow it.
- **Clock widget**: add from the launcher widget picker (`Widgets → Edge → Clock`, 2×1). The weather glyph is decorative (Auto = sun/day, moon/night; or pin Sunny/Night/Thunder).
- **App icons**: open the Icons tab, pick an app and glyph, confirm the pin prompt, then move the shortcut into the dock.

## How it works

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the component map, gesture pipeline, permission model, preference keys, and widget/shortcut details.

## Limitations

- Edge strips occupy the system back-gesture zone; horizontal swipes are ignored by Edge and still reach the system on the tested launcher. Narrow the strip if a launcher behaves differently.
- Auto-scroll and global actions require the accessibility service; brightness requires `WRITE_SETTINGS`.
- The action panel is an app overlay, not a system panel.
- Only media volume is adjusted.

## Credits

- **LED Dot-Matrix 400** — bundled for personal use; see [third_party/led-dot-matrix/README.txt](third_party/led-dot-matrix/README.txt). Swap the font in `app/src/main/res/font/` if you need a different license.
- Dot mark and weather glyphs — source assets under [design/](design/).

## License

MIT — see [LICENSE](LICENSE).
