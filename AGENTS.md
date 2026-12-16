# Tandrift build and verification

Run from the repository root. This is a native Java project with a Python build driver. Use Python 3.11+ and the commands below. No Gradle wrapper, Android Studio project, pip packages, signing secrets or Play credentials are needed for an APK.

1. Run `python make_apk.py`. On Windows x64 it fetches SHA-256 pinned tools into .tools/ on first use. On Linux or macOS set JAVA_HOME and ANDROID_HOME as described in README.md. Use python3 if appropriate.
2. Run `python test.py` and check that the 10,000-puzzle sweep passes.
3. Deliver `build/Tandrift-local.apk`. The build verifies the signature, alignment and zero requested permissions. If needed, compute the SHA-256 with Python hashlib or Get-FileHash. Keep the signing files outside the repository. Use release.ps1 only for an intentional separate distribution build.

Build replaces build/. Keep .tools/, build/, release/, personal keys, passwords and device saves out of commits. CI uploads just the signed test APK. Do not clear device data or uninstall an existing game to resolve a signature mismatch. Use an isolated emulator or a different device for that case.

For code changes keep the offline and ad-free design. Preserve the Journey seed mapping, the path encoding, old save compatibility and the guarantee that every reachable state has a solution. Add regression coverage under tests/ and rerun both commands. See DEVELOPMENT.md for the emulator recipe and the solver design.
