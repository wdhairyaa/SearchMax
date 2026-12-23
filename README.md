# SearchMax

A fast, offline, zero-bloat Android search popup styled with Material 3 Expressive design and variable typography.

[![Version](https://img.shields.io/badge/version-1.1-3B82FF?style=flat-square)](https://github.com/wdhairyaa/SearchMax/releases/latest)
[![Android](https://img.shields.io/badge/Android-13%2B-34A853?style=flat-square)](https://github.com/wdhairyaa/SearchMax/releases/latest)
[![Offline](https://img.shields.io/badge/Internet_Permission-None-1E66F5?style=flat-square)](#privacy)

---

## Screenshots

### Search Popup (Dark and Light Mode)

<table>
  <tr>
    <td align="center">
      <img src="screenshots/popup_search_dark.jpg" alt="SearchMax search popup in dark mode" width="230" /><br />
      <sub>Search results (Dark)</sub>
    </td>
    <td align="center">
      <img src="screenshots/popup_search_light.jpg" alt="SearchMax search popup in light mode" width="230" /><br />
      <sub>Search results (Light)</sub>
    </td>
    <td align="center">
      <img src="screenshots/tool_calculator.jpg" alt="SearchMax floating calculator tool" width="230" /><br />
      <sub>Floating Calculator tool</sub>
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center">
      <img src="screenshots/popup_empty_dark.jpg" alt="SearchMax empty search popup in dark mode" width="230" /><br />
      <sub>Blank state (Dark)</sub>
    </td>
    <td align="center">
      <img src="screenshots/popup_empty_light.jpg" alt="SearchMax empty search popup in light mode" width="230" /><br />
      <sub>Blank state (Light)</sub>
    </td>
  </tr>
</table>

### Search Tab

<table>
  <tr>
    <td align="center" valign="top">
      <img src="screenshots/tab_search_scope.jpg" alt="Offline search scope settings" width="250" /><br />
      <sub>Offline Search Scope</sub>
    </td>
    <td align="center" valign="top">
      <img src="screenshots/tab_search_limits.jpg" alt="Result limits and Enter behavior" width="250" /><br />
      <sub>Results & Behavior</sub>
    </td>
    <td align="center" valign="top">
      <img src="screenshots/tab_search_empty_state.jpg" alt="Empty state modes" width="250" /><br />
      <sub>Empty State</sub>
    </td>
  </tr>
</table>

### Settings Tab

<table>
  <tr>
    <td align="center" valign="top">
      <img src="screenshots/tab_settings_triggers.jpg" alt="Status checks and trigger shortcuts" width="196" /><br />
      <sub>Status & Triggers</sub>
    </td>
    <td align="center" valign="top">
      <img src="screenshots/tab_settings_edge_handle.jpg" alt="Floating edge handle settings" width="196" /><br />
      <sub>Floating Edge Handle</sub>
    </td>
    <td align="center" valign="top">
      <img src="screenshots/tab_settings_appearance.jpg" alt="Popup blur, dim, landscape side, and haptics" width="196" /><br />
      <sub>Popup Appearance</sub>
    </td>
    <td align="center" valign="top">
      <img src="screenshots/tab_settings_theme.jpg" alt="Colors, static palette, and AMOLED theme" width="196" /><br />
      <sub>Colors & Theme</sub>
    </td>
  </tr>
</table>

---

## Features

### Near-0ms Offline Search
- **Always warm in memory:** Pre-loads apps, shortcuts, and settings before the popup opens.
- **Instant cold-start snapshot:** Reads a tiny cached index immediately after reboot while refreshing quietly in the background.
- **Live app tracking:** Listens to Android's `LauncherApps.Callback` so installs, uninstalls, and shortcuts stay up to date with no polling.
- **Same-frame matching:** Pre-tokenized lowercase words, word prefixes, initials (like `yt` for YouTube), a first-character lookup bucket, slight 1-character typo matching, and progressive narrowing run synchronously with zero debounce delay.
- **Optional package-name matching (off by default):** Toggle hidden package ID search on or off in Search Scope.
- **Pre-rasterized icon cache:** App icons are bounded and cached ahead of time as bitmaps so rows paint cleanly without stuttering.
- **In-memory Contacts:** When enabled, contacts load once into RAM and stay updated via a `ContentObserver`, keeping keystrokes instant.

### Triggers
- **Default Digital Assistant:** Long-press the power button or swipe diagonally from a bottom corner (also unlocks live app shortcut launching).
- **Quick Settings Tile:** Uses Android 14+ `PendingIntent` launching so the shade collapses cleanly into the popup.
- **Resizable Home Screen Widget (2x1 to 5x1):** Material You pill search bar that launches the translucent floating popup.
- **Home Screen Shortcut:** Pin a one-tap icon directly from Settings.
- **Direct-to-Search App Icon (optional, off by default):** Let tapping SearchMax (or assigning it to Quick Tap / side-button double-press) open the popup right away.
- **Floating Edge Handle (optional):** Summon SearchMax from any app with sliders for **vertical position**, **handle size**, **handle thickness**, **opacity**, and **edge margin** (0 px sits completely flush against the bezel). Includes **AMOLED burn-in protection** that fades the handle invisible after 2, 3, or 5 minutes while keeping its invisible touch zone active.

### Bundled Results and Tools
When typing, results appear cleanly above the pinned bottom search bar from top to bottom:
1. **Quick Search Actions:** Google, Play Store, YouTube, Default Browser, plus custom URL templates (`{query}` placeholder), all toggleable and drag-reorderable.
2. **Tools (rounded pills, also shown in blank state):** Built-in **Calculator** and **Calendar** (Month view with tappable scrollable Month/Year picker) that morph directly inside the popup, all toggleable and drag-reorderable from the Search tab.
3. **Contacts bundle:** Separate group with configurable limit (2 to 10, default 2) and one-tap **WhatsApp** and **Call** actions.
4. **Phone Settings bundle:** Offline shortcuts for Wi-Fi, Bluetooth, Display, Battery, Dark theme, Apps, and more.
5. **Apps + App Shortcuts bundle:** Highest priority, closest to your thumb, sharing a configurable limit (2 to 10, default 5). Apps always fill slots first, with expandable shortcut chevrons on apps that have shortcuts. When SearchMax is set as the default digital assistant, Android enables full live and static shortcut launching.

Also includes:
- **Highlight #1 match + Enter to open** toggle so you always know what pressing Enter launches.
- **3 empty state modes:** Blank, Recently launched (last 4), or Most used (uses optional Usage Access when granted, with local fallback).
- **120Hz / 90Hz / 60Hz support** with gentle, bottom-anchored spring animations so only the top edge of the popup resizes as results change.

### Customization and Fonts
- **Wallpaper dynamic colors** (Material You) or **6 static palettes** (Pixel Sky, Eucalyptus, Terracotta, Soft Iris, Amber, Soft Rose).
- **AMOLED pure-black mode** for both the app and floating popup.
- Live **blur** and **dim** sliders, plus **landscape left/right** sheet placement.
- **11 built-in variable fonts** with varying weights: Google Sans Flex (default), Roboto, Geist, Inter, Montserrat, Plus Jakarta Sans, DM Sans, Nunito, Space Grotesk, JetBrains Mono, and Source Serif 4.
- **Custom font import:** Pick any `.ttf` or `.otf` font file from your device.

---

## Privacy

SearchMax requests **zero `INTERNET` permission** and runs fully offline. Web and Play Store quick search actions simply hand your query off to the corresponding app or browser on your device.

Optional permissions are only used for the specific features you turn on:
- `READ_CONTACTS` (optional, runtime): Only requested if you enable Contacts search. Contacts stay strictly in local memory.
- `PACKAGE_USAGE_STATS` (optional): Only used if you choose Most Used apps and want system-wide rankings instead of SearchMax launch counts.
- `SYSTEM_ALERT_WINDOW` and `FOREGROUND_SERVICE_SPECIAL_USE` (optional): Only used when the Floating Edge Handle is turned on.
- `QUERY_ALL_PACKAGES`: Required for full offline app and static shortcut discovery (direct install / sideload).
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`: Lets the Battery optimization card open Android's prompt directly.

*Note on app shortcuts:* Android restricts live/dynamic app shortcuts to the default home launcher, so SearchMax indexes built-in static shortcuts from app manifests on a best-effort basis and only shows entries Android allows other apps to launch.

---

## Installation

1. Download **`SearchMax-1.0-release.apk`** (6.6 MB, R8-optimized) from the [Releases page](https://github.com/wdhairyaa/SearchMax/releases/latest).
2. Install it on your Android 13+ (API 33+) device.
3. Open **SearchMax**, complete the short welcome screen, and configure your preferred triggers, search scope, fonts, and appearance.

---

## Build from Source

Requirements: Android SDK 35, JDK 17+, and Gradle 8.8+.

```bash
git clone https://github.com/wdhairyaa/SearchMax.git
cd SearchMax
gradle assembleDebug
```

For an R8-minified release APK (skipping online lint downloads if offline):

```bash
gradle assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
```

---

## License and Contributing

Released under the [MIT License](LICENSE). You are welcome to fork this repository, modify it, and build your own version.

This repository does **not** accept pull requests. See [CONTRIBUTING.md](CONTRIBUTING.md) for details.
