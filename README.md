# YouTube Details — Mobile (Android)

Mobile version of the YouTube Details tool. Paste a YouTube **channel link** or
**video link** and get full details with 1-click copy.

- **Video link = all details:** Channel Details on top, sticker stats
  (Views / Likes / Comments / Subscribers / Upload Time in Bangladesh time /
  Duration / Category), Title box, Description box (exact spacing preserved),
  Keyword box (comma copy), full thumbnail preview + download to phone Downloads.
- **Channel link = channel details only:** name, handle, ID, subscribers, total
  views, videos, joined, country, category (derived from latest videos — YouTube
  does not publish a separate channel category), **Channel Keywords** box
  (keywords set inside the channel, 1-click comma copy), monetization estimate
  (labelled, not confirmed), latest videos, avatar/banner download.
- Title / Description / Keyword / Channel Keywords: **Edit / Copy / Reset** —
  copy uses your edited text.
- **Recent:** thin one-line rows — a video search shows just the video title,
  a channel search shows just the channel name. Tap to reopen.
- Optional **YouTube Data API v3** key in Settings (masked, stored only on the
  phone, never embedded): exact category, exact stats, exact channel keywords
  (`brandingSettings`). Works without a key using public data.
- Share a YouTube link to the app, or open a YouTube link with it.

## Install

Download `YouTube-Details-v2026.12.30.1.apk`, tap it, allow "Install unknown
apps" if Android asks. No account needed.

## Build via GitHub Actions

1. Push this folder to a GitHub repository (branch `main`).
2. GitHub → **Actions** tab → **Build APK** runs automatically on every push
   (or run it manually with **Run workflow**).
3. Open the finished run → **Artifacts** → download **YouTube-Details-APK**
   (contains the APK).
4. For a permanent download link: push a tag like `v2026.12.30.1` — the
   workflow also publishes the APK as a **Release** asset.

## Build locally

Needs JDK 17 and Android SDK (platform 34 + build-tools 34.0.0):

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./build.sh
# -> dist/YouTube-Details-v2026.12.30.1.apk
```

No Gradle needed: `build.sh` uses aapt2 + javac + d8 + zipalign + apksigner.
Signing uses `KEYSTORE_PATH` / `KEYSTORE_PASS` / `KEY_ALIAS` / `KEY_PASS` env
vars if set, otherwise a local debug keystore (fine for sideloading; use your
own keystore for Play Store / long-term updates so signatures stay the same).

## Structure

- `app/src/main/java/com/siam/ytdetails/MainActivity.java` — WebView shell +
  native bridge (clipboard paste/copy, Downloads, API-key storage, fetch).
- `app/src/main/assets/index.html` — the whole UI + details logic
  (black & navy, orange paste box, sticker badges).
- `.github/workflows/build-apk.yml` — CI build + artifact + release asset.
