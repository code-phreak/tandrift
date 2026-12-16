import os,sys,subprocess,zipfile,concurrent.futures as cf,xml.etree.ElementTree as ET,hashlib,pathlib,json
os.chdir(pathlib.Path(__file__).parent)
def fetch(url,file):
 print(file,flush=True)
 subprocess.run(['curl.exe','--retry','2','-fsSL',url,'-o',file],check=True)
def unpack(file,path):
 with zipfile.ZipFile(file) as z:z.extractall(path)
def task(name):
 if name=='jdk':
  fetch('https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse','jdk.zip')
  unpack('jdk.zip','java')
 elif name=='bundle':
  fetch('https://api.github.com/repos/google/bundletool/releases/latest','bt.json')
  fetch(next(a['browser_download_url'] for a in json.load(open('bt.json'))['assets'] if a['name'].startswith('bundletool-all-')),'bundletool.jar')
 else:
  base='https://dl.google.com/android/repository/'
  repo='repository.xml'
  if name.startswith('system-images'):
   base+='sys-img/android/'
   repo='images.xml'
   fetch(base+'sys-img2-3.xml',repo)
  p=next(p for p in ET.parse(repo).findall('remotePackage') if p.get('path')==name and p.find('channelRef').get('ref')=='channel-0')
  a=next(x.find('complete') for x in p.findall('archives/archive') if x.findtext('host-os') in (None,'windows'))
  f=a.findtext('url')
  fetch(base+f,f)
  assert hashlib.file_digest(open(f,'rb'),'sha1').hexdigest()==a.findtext('checksum')
  path=pathlib.Path('sdk')/('/'.join(name.split(';')[:-1]) if ';' in name else '')
  unpack(f,path)
  if name.startswith(('platforms','build-tools')):
   old=path/zipfile.ZipFile(f).namelist()[0].split('/')[0]
   if old.name!=name.split(';')[1]:old.rename(path/name.split(';')[1])
 print('ready',name,flush=True)
with cf.ThreadPoolExecutor(5) as pool:
 for future in cf.as_completed([pool.submit(task,n) for n in sys.argv[1:]]):
  if future.exception(): print(repr(future.exception()),flush=True)
