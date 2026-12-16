![Tandrift](docs/feature-1024x500.png)

# Tandrift

A native, offline Android puzzle game. Swipe to move the circle. The diamond moves in the opposite direction. Use a wall to hold one shape still while you line up the other.

No permissions needed. No ads. Ever.

<p align="center">
<img width="28%" alt="Journey" src="docs/01-start.png">
<img width="28%" alt="Focus" src="docs/02-focus.png">
<img width="28%" alt="Expert hint" src="docs/05-expertHint.png">
</p>

Journey levels are deterministic. Open Mode to jump to any number or restart from level 1. Each level remembers unfinished moves. Gentle, Focus, Expert and Daily have separate saves.

## License

The source code is available under the [MIT License](LICENSE). The name, logo, artwork, audio and store graphics are excluded from that license. Use a separate application ID, branding, assets and signing key for your own distribution.

## Build on Windows x64

A clean checkout needs Python 3.11+, PowerShell, curl.exe and the Android SDK licenses applicable to your use. Run `python bootstrap.py` once to acquire and hash-check Temurin 21.0.13.1+2, Android platform 36 r2, build tools 36.0.0 and bundletool 1.18.3. No global SDK or Gradle installation is needed.

- `python test.py` runs the pure Java checks and the 10,000-puzzle sweep.
- `python build.py` compiles an unsigned APK and bundle module under build/. Generated build/ is replaced each time.
- `./release.ps1` in PowerShell builds and signs both outputs, verifies signatures and alignment, validates the bundle, then checks a locally signed bundle-derived test APK in build/. The initial unsigned intermediate produced by bundletool is intentional. Only the two files in release/ are for distribution.
- The signing script uses the current Windows user's protected TandriftSigning folder in LocalAppData. A fresh user profile without that directory will create a different key. Keep your key private and back it up for updates. Build timestamps and signatures can differ between rebuilds.
- WAV files are included. Regenerate with `python tones.py`. Optional store art and screenshot scripts use Pillow 13.0.0, installable with `python -m pip install --target .tools/py Pillow==13.0.0`. Run `python artwork.py` for the icon and feature image.

## Tests and implementation

Board contains precomputed single-piece transitions. Solver builds an exact distance table by reverse breadth-first search. Each legal predecessor is either a neighbor stepping in, or the same cell blocked in the forward direction. The hint follows a decreasing edge. A forward search in Generator evaluates goals using shortest distance, minimum independent stops on shortest paths, direct travel and board geometry. Every accepted goal must remain reachable from all states reachable from the start. Search is bounded to 32 candidate layouts with per-tier validated fallbacks. Sessions cache their board and distance table. Keep seed arithmetic and the versioned generator stable across updates so previous saves continue to replay.

Journal stores the best result by path and puzzle plus in-progress move sequences. Storage serializes checksummed copies with Android AtomicFile, off the UI thread. Playfield and Art draw the board, animations and accessible controls. Main handles lifecycle, audio and input. Sheets supplies secondary UI.

The optional UI test uses a disposable API 36 x86_64 emulator, 1080×1920 at 420 dpi, gesture navigation, English, normal font size, ADB server port 5041, serial emulator-5582. Install the release build first. `python ui_test.py` clears only this emulator's Tandrift data. Platform tools go in .tools/sdk/platform-tools. For local recreation, copy the three scripts in qa/ into .tools/, run `python .tools/fetch.py platform-tools emulator 'system-images;android-36;default;x86_64'` after downloading Google's repository2-3.xml to .tools/repository.xml, then run .tools/start.ps1. For the optional minimum SDK smoke test use the API 26 system image instead and oreo.ps1 with TEST_PORT set to 5584. 

The app ships original artwork, generated sounds and Android platform typography. It embeds no third-party fonts, music, graphics, SDKs or native binaries. No separate third-party runtime notices identified.

