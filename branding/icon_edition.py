# Radify Icon Edition. Run with Python 3.10+ and the supplied original Core release.
import sys,zipfile,re,struct,hashlib
from pathlib import Path
wd=Path(__file__).resolve().parent
base=wd.parent
apk=Path(sys.argv[1])
if hashlib.sha256(apk.read_bytes()).hexdigest() != "b7f3f0c67a5bdb4822bf6a5ea76da0ea5451ea4b26a8f4332d6cc6372e4737e3":
 raise ValueError("The original InterTune 0.13.5 Core 106 APK is required.")
z=zipfile.ZipFile(apk)
import xml.etree.ElementTree as ET
protected=re.compile('^(help_translate|poll|news_|announcement_|usage_count|update_|oobe_update|background_update|dl_|unofficial_build|lastfm_unavailable|problem_report|support_|crash_newer|new_report|together_dev)')
if not (base/'app/src/main/res/values/strings-ot.xml').is_file():
 raise FileNotFoundError("Keep the branding directory inside the complete Radify project.")
skip=set()
for f in (base/'app/src/main/res').glob('values*/strings*.xml'):
 for item in ET.parse(f).getroot().findall('string'):
  if protected.match(item.get('name','')):
   val=''.join(item.itertext()).strip('"').replace("\\'","'").replace('\\n','\n').replace('\\"','"')
   if 'InterTune' in val:skip.add(val.encode())
assets=wd/'assets'
old='dev.skye.intertune'
new='dev.radify.android'
assert len(old)==len(new)
def change(raw,before,after,n=1):
 assert raw.count(before)==n and len(before)==len(after),(before,raw.count(before))
 return raw.replace(before,after)
def replace_strings(blob):
 blob=bytearray(blob)
 p=struct.unpack_from('<H',blob,2)[0]
 kind,h,total,c,sc,f,start,st=struct.unpack_from('<HHIIIIII',blob,p)
 assert kind==1 and f&256
 def get(pos):
  a=blob[pos]
  if a<128:return a,pos+1
  return (a&127)*256+blob[pos+1],pos+2
 def enc(num):return bytes([num]) if num<128 else bytes([128+num//256,num%256])
 hit=0;seen=set();labels=0
 for i in range(c):
  o=p+start+struct.unpack_from('<I',blob,p+h+i*4)[0]
  if o in seen:continue
  seen.add(o)
  if i<sc and struct.unpack_from('<I',blob,p+h+4*(c+i))[0]!=0xffffffff:continue
  units,ptr=get(o)
  n,ptr=get(ptr)
  raw=bytes(blob[ptr:ptr+n])
  if raw in skip or b'InterTune' not in raw or re.search(rb'http|github|[/\\]|\.apk|copyright|mailto|@|\.zip|\.db|\.json|\.log',raw,re.I):continue
  if raw==b'InterTune':labels+=1
  rep=raw.replace(b'InterTune',b'Radify')
  packed=enc(units+len(rep)-n)+enc(len(rep))+rep+b'\0'
  end=ptr+n+1
  assert len(packed)<=end-o
  blob[o:end]=packed.ljust(end-o,b'\0')
  hit+=1
 print('renamed',hit,'app labels',labels)
 assert labels
 return bytes(blob)
legacy={}
for group,names in [('icon','9w yn FS RJ o-'),('round','zR 8c wb fO Gc')]:
 for name,size in zip(names.split(),[48,72,96,144,192]):legacy['res/'+name+'.png']=assets/(group+str(size)+'.png')
layers={'res/z21.xml':'launcher_foreground','res/WE.xml':'launcher_monochrome'}
with zipfile.ZipFile(wd/'unsigned.apk','w') as dst:
 for item in z.infolist():
  k=item.filename
  if re.fullmatch('META-INF/[^/]+[.](SF|RSA|DSA|EC|MF)',k):continue
  b=z.read(item)
  if k=='AndroidManifest.xml':
   b=change(b,old.encode('utf-16le'),new.encode('utf-16le'),6)
  elif k=='resources.arsc':
   b=replace_strings(b)
   b=change(b,old.encode('utf-16le'),new.encode('utf-16le'))
   b=change(b,(old+'.systemsearch').encode(),(new+'.systemsearch').encode())
   for name in layers:b=change(b,name.encode(),name.replace('.xml','.png').encode())
   b=change(b,bytes.fromhex('6455edff'),bytes.fromhex('0e0b0aff'))
  elif k=='res/Eq.xml':
   b=change(b,old.encode()+b'\0',new.encode()+b'\0')
  elif k in legacy:b=legacy[k].read_bytes()
  elif k in layers:
   b=(assets/(layers[k]+'.png')).read_bytes()
   k=k.replace('.xml','.png')
  dst.writestr(k,b,compress_type=item.compress_type)
print((wd/'unsigned.apk').stat().st_size)