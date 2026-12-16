"""Fetch pinned build inputs into .tools on Windows. Game builds are offline after this."""
from pathlib import Path
import hashlib,subprocess,zipfile
here=Path(__file__).resolve().parent/'.tools'
here.mkdir(exist_ok=True)
google='https://dl.google.com/android/repository/'
def obtain(name,url,sha,folder=None,rename=None):
    path=here/name
    download=not path.exists()
    candidate=path.with_suffix('.part') if download else path
    if download:
        subprocess.run(['curl.exe','--retry','2','-fsSL',url,'-o',str(candidate)],check=True)
    with candidate.open('rb') as stream:
        digest=hashlib.file_digest(stream,'sha256').hexdigest()
    if digest!=sha.lower():raise ValueError('Checksum mismatch for '+name)
    if download:candidate.replace(path)
    print('Verified',name)
    if folder:
        with zipfile.ZipFile(path) as archive:
            root=here/folder/archive.namelist()[0].split('/')[0]
            dest=root.with_name(rename) if rename else root
            if not dest.exists():
                archive.extractall(here/folder)
                if root!=dest:root.rename(dest)
obtain('jdk.zip','https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip',
       'BBEBEA1469996B276683C9299C227B294F85C847039C82633218186A4AD4FBF2','java')
obtain('platform-36_r02.zip',google+'platform-36_r02.zip',
       '37607369A28C5B640B3A7998868D45898EBCB777565A0E85F9ACF36F29631D2E','sdk/platforms','android-36')
obtain('build-tools_r36_windows.zip',google+'build-tools_r36_windows.zip',
       'AA1095CB14D83E483818A748A2C06FAAEB8E601561B06A356A119A1B2CA280D3','sdk/build-tools','36.0.0')
obtain('bundletool.jar','https://github.com/google/bundletool/releases/download/1.18.3/bundletool-all-1.18.3.jar',
       'A099CFA1543F55593BC2ED16A70A7C67FE54B1747BB7301F37FDFD6D91028E29')
