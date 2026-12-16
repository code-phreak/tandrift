## Tests and implementation

Board contains precomputed single-piece transitions. Solver builds an exact distance table by reverse breadth-first search. Each legal predecessor is either a neighbor stepping in, or the same cell blocked in the forward direction. The hint follows a decreasing edge. A forward search in Generator evaluates goals using shortest distance, minimum independent stops on shortest paths, direct travel and board geometry. Every accepted goal must remain reachable from all states reachable from the start. Search is bounded to 32 candidate layouts with per-tier validated fallbacks. Sessions cache their board and distance table. Keep seed arithmetic and the versioned generator stable across updates so previous saves continue to replay.

Journal stores the best result by path and puzzle plus in-progress move sequences. Storage serializes checksummed copies with Android AtomicFile, off the UI thread. Playfield and Art draw the board, animations and accessible controls. Main handles lifecycle, audio and input. Sheets supplies secondary UI.

The optional UI test uses a disposable API 36 x86_64 emulator, 1080×1920 at 420 dpi, gesture navigation, English, normal font size, ADB server port 5041, serial emulator-5582. Install the release build first. `python ui_test.py` clears only this emulator's Tandrift data. Platform tools go in .tools/sdk/platform-tools. For local recreation, copy the three scripts in qa/ into .tools/, run `python .tools/fetch.py platform-tools emulator 'system-images;android-36;default;x86_64'` after downloading Google's repository2-3.xml to .tools/repository.xml, then run .tools/start.ps1. For the optional minimum SDK smoke test use the API 26 system image instead and oreo.ps1 with TEST_PORT set to 5584.

The app ships original artwork, generated sounds and Android platform typography. It embeds no third-party fonts, music, graphics, SDKs or native binaries. No separate third-party runtime notices identified.

## Browser parity

The static site is served directly from docs/ under the repository path. Keep all asset URLs relative. Run `python test.py` followed by `node tests/browser-state.mjs` and `node tests/parity.mjs` (Node 22 or newer). The Java fixture fingerprints every state reachable from each start, its remaining distance and its preferred hint. The JS tests compare 10,000 generated cases, five introductory puzzles, eight fallbacks and three extra levels to that reference. The browser implementation uses BigInt for Java-compatible random seeds and 64-bit wall masks.

Increment the cache version in docs/sw.js whenever a cached file changes, and update its file list when adding a runtime dependency. Close prior tabs to activate the new cache. Only the game shell and privacy page are cached. Do not cache screenshots, GitHub links or game progress in the service worker.
