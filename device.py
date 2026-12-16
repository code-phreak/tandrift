import subprocess,time,os,sys,pathlib
P=pathlib.Path
os.environ["ANDROID_USER_HOME"]=str(P(".tools/home").resolve())
sys.path.insert(0,'.tools/py')
from PIL import Image
app="games.tandrift.puzzle"
serial='emulator-'+os.environ.get('TEST_PORT','5582')
apk="release/Tandrift-1.0.1.apk"
def adb(*args):
    assert serial in ('emulator-5582','emulator-5584')
    return subprocess.check_output(['.tools/sdk/platform-tools/adb.exe','-P','5041','-s',serial,*map(str,args)],timeout=35)
def sh(cmd):
    return adb('shell',cmd).decode('utf8','replace').strip()
def snap(name):
    time.sleep(.52)
    path=P('.tools')/(name+'.png')
    path.write_bytes(adb('exec-out','screencap','-p'))
    im=Image.open(path).convert('RGB')
    im.thumbnail((610,850))
    im.save('.tools/'+name+'-view.png')
def start():
    print(sh('am start -W -n '+app+'/.Main'))
def run(action):
    if action=='install':print(adb('install','-r',apk))
    elif action=='start':start()
    elif action=='stop':sh('am force-stop '+app)
    elif action=='xml':print(sh('uiautomator dump /sdcard/tandrift.xml >/dev/null; cat /sdcard/tandrift.xml'))
    elif action.startswith('@'):snap(action[1:])
    elif action.startswith('!'):time.sleep(float(action[1:]))
    else:print(sh(action))
if __name__=='__main__':
    for action in sys.argv[1:]:run(action)

