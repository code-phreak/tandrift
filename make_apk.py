"""Build and sign a personal APK without production credentials."""
import os
from pathlib import Path
import secrets
import subprocess
import sys

root = Path(__file__).resolve().parent
os.chdir(root)


def prepare_tools():
    if sys.version_info < (3, 11):
        raise SystemExit("Use Python 3.11 or later.")
    if os.name == 'nt' and not os.getenv('TANDRIFT_SYSTEM_TOOLS'):
        subprocess.run([sys.executable, 'bootstrap.py'], check=True)
    elif not all(os.getenv(key) for key in ('JAVA_HOME', 'ANDROID_HOME')):
        raise SystemExit("Set JAVA_HOME to JDK 21 and ANDROID_HOME to the SDK with platform 36 and build-tools 36.0.0.")


def sign_personal_apk(build):
    # Keep development signing material outside Git and separate from release.ps1.
    home = Path.home() / '.android' / 'tandrift-local'
    home.mkdir(mode=0o700, parents=True, exist_ok=True)
    key = home / 'local.p12'
    secret = home / 'local.pass'
    if not secret.exists():
        if key.exists():
            raise SystemExit("Missing local.pass. Restore your original local signing files.")
        with os.fdopen(os.open(secret, os.O_WRONLY | os.O_CREAT | os.O_EXCL, 0o600), 'w') as f:
            f.write(secrets.token_urlsafe(32))
    os.environ['TANDRIFT_LOCAL_PASSWORD'] = secret.read_text().strip()
    try:
        if not key.exists():
            build.run(build.jdk / ('keytool' + build.exe), '-genkeypair', '-alias', 'local',
                      '-keyalg', 'RSA', '-keysize', '3072', '-validity', '12000',
                      '-dname', 'CN=Tandrift Local', '-storetype', 'PKCS12',
                      '-keystore', key, '-storepass:env', 'TANDRIFT_LOCAL_PASSWORD')
        apk = build.out / 'Tandrift-local.apk'
        build.sign('sign', '--ks', key, '--ks-pass', 'env:TANDRIFT_LOCAL_PASSWORD',
                   '--v4-signing-enabled', 'false', '--out', apk, build.out / 'unsigned.apk')
    finally:
        del os.environ['TANDRIFT_LOCAL_PASSWORD']
    build.sign('verify', '--verbose', apk)
    build.run(build.bt / ('zipalign' + build.exe), '-c', '4', apk)
    permissions = subprocess.check_output([build.aapt, 'dump', 'permissions', apk], text=True)
    if 'uses-permission' in permissions:
        raise SystemExit('Unexpected permissions in APK')
    print('Verified signed APK with no requested permissions:', apk.resolve())


if __name__ == '__main__':
    prepare_tools()
    import build
    build.compile_app()
    sign_personal_apk(build)
