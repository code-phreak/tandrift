![Tandrift](docs/feature-1024x500.png)

# Tandrift

**[Play Tandrift in your browser](https://code-phreak.github.io/tandrift/)** · [Build the Android APK](#build-your-own-apk)

Swipe to move the circle. The diamond moves in the opposite direction. Use a wall to hold one shape still while you line up the other.

No permissions needed. No ads. Ever.

<p align="center">
<img width="28%" alt="Journey" src="docs/01-start.png">
<img width="28%" alt="Focus" src="docs/02-focus.png">
<img width="28%" alt="Expert hint" src="docs/05-expertHint.png">
</p>

Journey levels are deterministic. Open Mode to jump to any number or restart from level 1. Each level remembers unfinished moves. Gentle, Focus, Expert and Daily have separate saves.

In **Gentle**, **Focus** or **Expert**, tap **Random** to skip to a new puzzle at the same difficulty. It replaces your current attempt and keeps your best scores. **Restart** resets the current board instead.

## Play on the web

Open [code-phreak.github.io/tandrift](https://code-phreak.github.io/tandrift/) on a phone, tablet or computer. Swipe, drag or tap the arrows. You can also use the arrow keys or WASD, Z for undo, and H for a hint.

The web and native Android versions use identical puzzle seeds, shortest solutions and hint ordering. The daily board follows your local calendar. Each browser or app keeps its own progress. Supported browsers cache the game for offline play after the first visit. Clearing site data removes web saves.

To run locally, use `python -m http.server 8000 --bind 127.0.0.1 --directory docs` from the project root and visit [localhost:8000](http://localhost:8000). The web client uses plain HTML, CSS, SVG, JavaScript modules and Web Audio. It needs no build step or dependency install.

## Build your own APK

**Windows x64** needs Git, Python 3.11 or newer and the built-in curl.exe. Open PowerShell in a folder where you want to keep the project.

```powershell
git clone https://github.com/code-phreak/tandrift.git
cd tandrift
python make_apk.py
```

Already have the source? Run just the last command in the folder containing this README. If your Python launcher is called `py`, use `py -3 make_apk.py`.

**The file to install is [build/Tandrift-local.apk](#install-and-update).** It runs on Android 8.0 or later. The build verifies the APK signature, ZIP alignment and zero requested permissions.

On Windows the first build downloads about 350 MB of SHA-256 checked tools into `.tools/`. Subsequent builds use that cache offline. No global SDK, Android Studio, Gradle, pip packages or developer account required. Review the [Android SDK terms](https://developer.android.com/studio/terms) before downloading the tools.

### Build in GitHub Actions from any operating system

1. Fork this repository. Open **Actions** in your fork and enable workflows if prompted.
2. Select **Build APK** → **Run workflow** → **Run workflow** on the main branch.
3. Open the completed run and download **Tandrift-local** from Artifacts. Extract the ZIP and install the APK inside.

The workflow compiles, signs, verifies and tests the game. Each clean runner uses a disposable development key. For updates that preserve a save, use a local build from the same user profile each time.

### Linux, macOS or a preinstalled Android SDK

Use Python 3.11+, JDK 21 and Android SDK command-line tools. Set `JAVA_HOME` to the JDK folder and `ANDROID_HOME` to the SDK folder. With sdkmanager on your PATH, run the following.

```sh
sdkmanager "platforms;android-36" "build-tools;36.0.0"
python3 make_apk.py
python3 test.py
```

On Windows, set `$env:TANDRIFT_SYSTEM_TOOLS = "1"` to opt into this SDK path. Windows x64 is the tested local build environment.

## Install and update

Copy `build/Tandrift-local.apk` to your Android device and open it from Files. Android may ask you to allow that source to install apps. If you already use ADB with an authorized device, run `adb install -r build/Tandrift-local.apk`.

Personal builds use the application ID `games.tandrift.puzzle`. The first local build creates a development key and password file under `~/.android/tandrift-local/`. Both files are private. Keep them together, outside Git, if you want to install updates signed with the same key.

Android rejects updates signed with a different key. This applies when switching between a personal build, a CI build and the developer-signed APK. Uninstalling deletes local saves. Use a separate device or emulator to try another signature while retaining your current game.

## Tests and development

Run `python test.py` after the first build. The suite covers the movement rules, shortest paths, hints, level selection, restart, saves and 10,000 generated puzzles. Read [AGENTS.md](AGENTS.md) for an agent-ready checklist and [DEVELOPMENT.md](DEVELOPMENT.md) for the solver design and optional emulator tests.

The game uses the Android framework directly. Sources live in `src/`, Android resources in `res/`, and original sounds and the offline privacy policy in `assets/`.

For a separate Windows distribution build, `python bootstrap.py` followed by `.\release.ps1` in PowerShell produces a signed APK and Play bundle in `release/`. This uses a separate key in the current Windows profile, with a DPAPI-protected password. Do not use the disposable Actions key for a public release.

## License

[MIT](LICENSE) © 2026 code-phreak. Keep the copyright and license notice with copies or substantial portions of the project.
