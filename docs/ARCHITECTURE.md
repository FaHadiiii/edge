# Architecture

Edge is a single-module, framework-only Android app (no AndroidX and no third-party
libraries). It compiles with `compileSdk 35`, targets API 33, and supports API 26+.

## Component map

```mermaid
flowchart LR
    Edges[Screen edges] --> Service[EdgeService]
    Service -->|slide| Volume[AudioManager]
    Service -->|slide| Brightness[Settings.System]
    Service -->|double tap| Panel[Action panel]
    Service -->|double tap| AutoScroll[Auto-scroll loop]
    Panel --> Access[EdgeAccessibilityService]
    AutoScroll --> Access
    Access -->|dispatchGesture / performGlobalAction| System[Android system]
    Activity[MainActivity] <--> Prefs[(SharedPreferences)]
    Service <--> Prefs
    Widget[ClockWidget] <--> Prefs
    Boot[BootReceiver] --> Service
```

## Components

| Class | Role |
| --- | --- |
| `MainActivity` | App shell with three bottom tabs (Accessibility, Icons, Widget). Owns the zone map, zone popover, settings page, accent swatches, Icons tab, and widget controls. |
| `ZoneMapView` | Draws the four edge-zone bars flush on the page edges, rotated action labels, and diagonal hatching for unset zones. Emits taps per zone. |
| `EdgeService` | Foreground service. Adds invisible `TYPE_APPLICATION_OVERLAY` strips on both edges, detects slides and double taps, drives the HUD, action panel, brightness, and auto-scroll loop. |
| `EdgeAccessibilityService` | Accessibility service with `canPerformGestures`. Dispatches scroll gestures and performs global actions (Back, Home, Recents, Notifications). |
| `HudView` | Full-screen non-touchable overlay that shows a transient vertical volume/brightness bar and percentage. |
| `ClockWidget` | 2×1 clock widget. Renders time/date into a transparent bitmap with the bundled font and refreshes via an `AlarmManager` minute tick. |
| `BootReceiver` | Re-arms the clock tick and, when enabled, the edge service after boot. |
| `IconRenderer` | Renders 192×192 dark-tile icons with a white glyph for pinned shortcuts. |
| `Zones` | Action constants, names, defaults, and zone keys (`lt`, `lb`, `rt`, `rb`). |
| `Prefs` | Shared-preferences keys and accessors (file `edge`). |
| `Ui` | Applies the dot-matrix typeface across views and dialogs. |

## Gesture pipeline

1. `EdgeService` creates one full-height overlay strip per edge, 14 dp wide by
   default. Touches that start on a strip are consumed; touches elsewhere go to apps.
2. On `ACTION_DOWN`, the strip selects a zone from the vertical half of the touch:
   `(left|right) + (top|bottom)`.
3. A second `ACTION_DOWN` in the same zone within 350 ms (and within 40 dp) fires the
   zone's double-tap action.
4. A vertical drag engages after 12 dp of travel when `|dy| > |dx|`. Horizontal drags
   are cancelled, so back-swipes do not trigger the HUD.
5. Engaged slides accumulate distance in `step_dp` steps (16–80 dp, default 32 dp).
   Volume uses `AudioManager.adjustStreamVolume`; brightness writes
   `Settings.System.SCREEN_BRIGHTNESS` in 1/15 steps.
6. The HUD fades out 1.1 s after the last change.

## Action panel

- A touchable overlay with a dark square card.
- Configured by 8 slots in `panel_slot_<0..7>`; `none` slots are skipped.
- Buttons are 36 dp square icon views in a single vertical column.
- Actions: `autoscroll` (play/stop), `scroll_up`, `scroll_down`, `speed_up`,
  `speed_down`, `back`, `home`, `recents`, `notifications`, `close`, `none`.
- Speed buttons change the interval by 500 ms within 600 ms–10,000 ms.

## Permissions

| Permission / service | Used by |
| --- | --- |
| `SYSTEM_ALERT_WINDOW` | Edge strips, HUD, action panel |
| `WRITE_SETTINGS` | Brightness slide |
| `EdgeAccessibilityService` | Auto-scroll gestures and global actions |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Gesture service |
| `POST_NOTIFICATIONS` | Foreground-service notification |
| `SCHEDULE_EXACT_ALARM` | Clock widget minute ticks |
| `RECEIVE_BOOT_COMPLETED` | Re-arming after boot |

The app checks `Settings.canDrawOverlays`, `Settings.System.canWrite`, and
`Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`, and exposes buttons on the Settings
screen to open the relevant system pages.

## Preferences

File: `edge` (private SharedPreferences).

| Key | Type | Meaning |
| --- | --- | --- |
| `step_dp` | int | Distance per volume/brightness step (16–80, default 32) |
| `strip_width` | int | Edge strip width in dp (4–40, default 14) |
| `haptic` | bool | 12 ms tick per step |
| `accent` | int | ARGB accent color (red default; Grey is neutral `#8A8A8A`) |
| `weather_icon` | string | `auto`, `sunny`, `night`, `thunder` |
| `panel_interval` | long | Auto-scroll interval in ms (600–10000, default 1200) |
| `zone_slide_<zone>` | string | `volume`, `brightness`, `none` |
| `zone_tap_<zone>` | string | `panel`, `autoscroll`, `back`, `home`, `recents`, `notifications`, `close`, `none` |
| `panel_slot_<n>` | string | Panel slot action |
| `glyph.<package>` | int | Chosen glyph resource for a pinned shortcut |
| `tile.<package>` | bool | Tile vs bare glyph style for a pinned shortcut |
| `running` | bool | Edge service desired state |
| `icons_rounded_v1`, `icons_grey_v1` | bool | One-time pinned-shortcut refresh markers |

## Clock widget

Custom fonts in widget `TextView` layouts are broken in RemoteViews on Android 12,
so the clock and date are drawn into a transparent `Bitmap` with the bundled font
and shown in an `ImageView`. An `AlarmManager` alarm fires at each minute boundary;
`BootReceiver` re-arms it after a restart. A separate right-aligned `ImageView`
shows the decorative weather glyph.

## App icon shortcuts

`MainActivity` lists launchable apps (with a `<queries>` declaration for package
visibility on Android 11+). The glyph picker renders a 192×192 dark tile and pins a
long-lived shortcut through `ShortcutManager.requestPinShortcut`. The shortcut
intent targets the app's own launcher activity, so tapping it opens the app directly.
The chosen glyph/tile are stored so existing shortcuts can be re-rendered.

## Build

- Gradle 8.12 (wrapper), Android Gradle Plugin 8.9.1, Java 17 toolchain.
- `applicationId` and `namespace` are `app.edge.dev`.
- No dependencies; all UI is framework views and vector drawables.
