"""Build from pinned Windows tools or JAVA_HOME and ANDROID_HOME."""
import os,sys,zipfile,shutil,subprocess,pathlib
P=pathlib.Path
os.chdir(P(__file__).resolve().parent)
exe='.exe' if os.name=='nt' else ''
if os.name=='nt' and not os.environ.get('TANDRIFT_SYSTEM_TOOLS'):
    jdk=P('.tools/java/jdk-21.0.13.1+2/bin')
    sdk=P('.tools/sdk')
else:
    jdk=P(os.environ['JAVA_HOME'])/'bin'
    sdk=P(os.environ['ANDROID_HOME'])
bt=sdk/'build-tools/36.0.0'
android=sdk/'platforms/android-36/android.jar'
java=jdk/('java'+exe)
aapt=bt/('aapt2'+exe)
out=P('build')
dest=P('release')
def run(*args):
    subprocess.run(list(map(str,args)),check=True)
def bundle(*args):
    run(java,'-jar','.tools/bundletool.jar',*args)
def sign(*args):
    run(java,'-jar',bt/'lib/apksigner.jar',*args)
def compile_app():
    if out.exists(): shutil.rmtree(out)
    for name in ['classes','dex','gen']: (out/name).mkdir(parents=True)
    dest.mkdir(exist_ok=True)
    run(aapt,'compile','--dir','res','-o',out/'res.zip')
    for proto in [False,True]:
        run(aapt,'link','-o',out/('proto.zip' if proto else 'base.apk'),'-I',android,'--manifest','AndroidManifest.xml','--java',out/'gen','-A','assets',*(['--proto-format'] if proto else []),out/'res.zip')
    run(jdk/('javac'+exe),'-encoding','UTF-8','-source','8','-target','8','-Xlint:-options','-bootclasspath',str(bt/'core-lambda-stubs.jar')+os.pathsep+str(android),'-d',out/'classes',*P('src').glob('*.java'),*(out/'gen').rglob('*.java'))
    run(jdk/('jar'+exe),'cf',out/'app.jar','-C',out/'classes','.')
    run(java,'-cp',bt/'lib/d8.jar','com.android.tools.r8.D8','--release','--min-api','26','--lib',android,'--output',out/'dex',out/'app.jar')
    with zipfile.ZipFile(out/'base.apk','a') as z:z.write(out/'dex/classes.dex','classes.dex',zipfile.ZIP_DEFLATED)
    run(bt/('zipalign'+exe),'-f','4',out/'base.apk',out/'unsigned.apk')
    with zipfile.ZipFile(out/'proto.zip') as src,zipfile.ZipFile(out/'module.zip','w',zipfile.ZIP_DEFLATED) as z:
        for n in src.namelist(): z.writestr('manifest/'+n if n=='AndroidManifest.xml' else n,src.read(n))
        z.write(out/'dex/classes.dex','dex/classes.dex')
def package():
    key=os.environ['TANDRIFT_KEY']
    apk=dest/'Tandrift-1.0.2.apk'
    aab=dest/'Tandrift-1.0.2.aab'
    sign('sign','--ks',key,'--ks-pass','env:TANDRIFT_PASS','--v4-signing-enabled','false','--out',apk,out/'unsigned.apk')
    sign('verify','--verbose','--print-certs',apk)
    run(bt/('zipalign'+exe),'-c','4',apk)
    run(aapt,'dump','badging',apk)
    bundle('build-bundle','--modules=build/module.zip','--config=BundleConfig.json','--output='+str(aab),'--overwrite')
    run(jdk/('jarsigner'+exe),'-keystore',key,'-storepass:env','TANDRIFT_PASS',aab,'tandrift')
    run(jdk/('jarsigner'+exe),'-verify',aab)
    bundle('validate','--bundle='+str(aab))
    run(java,'-Duser.home=.tools/home','-jar','.tools/bundletool.jar','build-apks','--bundle='+str(aab),'--mode=universal','--output=build/test.apks','--overwrite')
    with zipfile.ZipFile(out/'test.apks') as delivery:delivery.extract('universal.apk',out)
    with zipfile.ZipFile(out/'universal.apk') as delivery,zipfile.ZipFile(apk) as direct:
        for z in [delivery,direct]:
            assert not any(n.startswith("lib/") for n in z.namelist())
            for tone in ['move','stop','solve']:
                assert z.getinfo('assets/'+tone+'.wav').compress_type==0
        for n in ['classes.dex','assets/privacy.html','assets/move.wav','assets/stop.wav','assets/solve.wav']:
            assert delivery.read(n)==direct.read(n)
    print('Verified DEX, assets and uncompressed audio delivery')
    sign('sign','--ks',key,'--ks-pass','env:TANDRIFT_PASS','--v4-signing-enabled','false','--out',out/'test-delivery.apk',out/'universal.apk')
    sign('verify',out/'test-delivery.apk')
if __name__=='__main__':
    compile_app()
    if 'release' in sys.argv:package()
