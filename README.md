<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="Selah Bible Logo" width="128" />
</p>

<h1 align="center">Selah Bible</h1>

<p align="center">
  <strong>Offline, Battery-First Android Bible App &amp; Home Screen Widgets</strong>
</p>

<p align="center">
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.selah.bible%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FArgSliver%2Fselah-bible%22%2C%22author%22%3A%22ArgSliver%22%2C%22name%22%3A%22Selah%20Bible%22%7D">
    <img src="https://github.com/ImranR98/Obtainium/blob/main/assets/graphics/badge_obtainium.png?raw=true" alt="Get it on Obtainium" height="54" />
  </a>
</p>

Selah Bible is a 100% offline, battery-optimized, open-source (MIT) Android Bible app built with Kotlin, Jetpack Compose, SQLite (WAL + FTS4), and lightweight `RemoteViews` home screen widgets.

## Why Selah Bible?
- **Zero Internet Permission**: Provably offline (`AndroidManifest.xml` does not request `INTERNET`, `ACCESS_NETWORK_STATE`, or `WAKE_LOCK`).
- **Battery Optimized**: Zero background polling services, zero wake locks, zero telemetry/analytics, passive midnight widget refreshes, and an **AMOLED True Black** theme.
- **Coherent, Non-Looping Verse of the Day**: Uses `SecureRandom` with persistent local history so passages don't repeat in a fixed yearly loop, automatically expands mid-sentence verses into complete thoughts, and stays synced between the app and home screen widget.
- **Opt-In Reading Challenges & Daily Streaks**:
  - Track your daily streak, longest streak, and 30-day activity heatmap with a lightweight check-in flame ripple animation.
  - Start any of 5 offline reading challenges only when you're ready: **Bible in a Year (Canonical)**, **Bible in a Year (Balanced)**, **New Testament in 90 Days**, **Psalms & Proverbs in 60 Days**, and **The Four Gospels in 30 Days**.
  - Optional 100% offline daily reminder notifications for your verse streak and active reading challenge.
- **Lightweight Home Screen Widgets**: Resizable **Verse of the Day** and **Favorite Verses** widgets built with pure `AppWidgetProvider` + `RemoteViews` — supports **Device Theme (Material You)**, AMOLED Black, Light, Paper, Sepia, Slate, and Translucent themes plus 3 text sizes.
- **Universal Offline Bible Imports**: Ships with a public-domain KJV Starter pack and imports your own **EPUB**, **PDF**, or pre-converted **SQLite** Bibles (KJV, NLT, NIV, ESV, MEV, 40+ translations, or custom) directly on-device, with multi-file combining, partial-coverage tracking, and an optional desktop pre-converter (`tools/convert_bible.py`).
- **Full Theme & Typography Customization**:
  - **Device Theme (Material You)** first in the list, **Catppuccin** (Mocha, Macchiato, Frappé, Latte), **Linux** palettes (Nord, Gruvbox Dark/Light, Dracula, Tokyo Night, Everforest Dark, Solarized Dark, Arch Blue, Ubuntu Yaru), plus classic Light, Dark, AMOLED Black, and Sepia themes.
  - Separate **Custom Colors** full theme builder and **Custom Accent Override** with an interactive **HSV Color Wheel + sliders**, plus a Light/Dark switch confirmation dialog so custom color setups aren't accidentally overwritten.
  - 5 built-in font families (**Serif**, **Sans-Serif**, **OpenDyslexic**, **Monospace**, **Editorial Script**), custom `.ttf` / `.otf` / `.woff` / `.woff2` font imports, font size, line height, letter spacing, paragraph mode, and wide book margins.
- **Study Tools & Offline Backup**: Side-by-side translation comparison, 5 highlight colors, favorites, personal study notes, instant offline FTS4 full-text search, and local JSON backup & restore.

## Importing Your Bibles (EPUB / PDF / SQLite)
- **In-App (Easiest)**: Copy your `.epub`, `.pdf`, or `.sqlite` Bible files to your phone, open **Selah → Studio → Offline Bibles**, and tap **EPUB**, **PDF**, or **SQLite**.
- **Desktop Pre-Converter (Optional)**: Convert large EPUB/PDF files to fast-loading `.sqlite` locally:
  ```bash
  python3 tools/convert_bible.py --input /path/to/Bible.epub --code KJV --name "King James Version" --output kjv.sqlite
  ```

## Release & Obtainium Auto-Updates
Tap the **Get it on Obtainium** badge above to add Selah Bible directly to Obtainium for automatic updates, or download the latest APK from [Releases](https://github.com/ArgSliver/selah-bible/releases).

## Building Locally
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
python3 -m unittest discover -s tools -v
```

## License
- **License**: Selah Bible source code is licensed under the [MIT License](LICENSE). User-imported Bible translations remain subject to their respective publishers' copyrights and are stored strictly locally on your device.
