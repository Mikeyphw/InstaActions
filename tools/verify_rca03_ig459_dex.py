"""Verify the exact IG459 DEX method/field inventory used by RCA03. No network or device access."""
import argparse
import hashlib
import json
import pathlib
import re
import struct
import zipfile
from functools import cached_property


class Dex:
 def __init__(self,b):self.b=b
 def u4(self,o):return struct.unpack_from('<I',self.b,o)[0]
 def leb(self,o):
  v=0
  for i in range(5):
   b=self.b[o];o+=1;v|=(b&127)<<(7*i)
   if b<128:return v,o
  raise ValueError('uleb')
 @cached_property
 def strings(self):
  n,o=self.u4(56),self.u4(60);out=[]
  for a in struct.unpack_from('<'+str(n)+'I',self.b,o):
   _,a=self.leb(a);out.append(self.b[a:self.b.index(0,a)].decode('utf8','replace'))
  return out
 @cached_property
 def types(self):
  n,o=self.u4(64),self.u4(68);return [self.strings[i] for i in struct.unpack_from('<'+str(n)+'I',self.b,o)]
 @cached_property
 def protos(self):
  n,o=self.u4(72),self.u4(76);t=self.types;out=[]
  for _,r,p in struct.iter_unpack('<III',self.b[o:o+n*12]):
   a='' if not p else ''.join(t[i] for i in struct.unpack_from('<'+str(self.u4(p))+'H',self.b,p+4));out.append((a,t[r]))
  return out
 @cached_property
 def fields(self):
  n,o=self.u4(80),self.u4(84);t=self.types;s=self.strings;return [(t[c],s[n],t[v]) for c,v,n in struct.iter_unpack('<HHI',self.b[o:o+8*n])]
 @cached_property
 def methods(self):
  n,o=self.u4(88),self.u4(92);t=self.types;s=self.strings;return [(t[c],s[n],*self.protos[p]) for c,p,n in struct.iter_unpack('<HHI',self.b[o:o+n*8])]
 def defs(self):
  n,o=self.u4(96),self.u4(100)
  for c,_flags,_super,_,_,_,p,_ in struct.iter_unpack('<8I',self.b[o:o+32*n]):
   if not p:continue
   sizes=[]
   for i in range(4): v,p=self.leb(p);sizes.append(v)
   fs=[]
   for k in sizes[:2]:
    idx=0
    for i in range(k):v,p=self.leb(p);idx+=v;_flags,p=self.leb(p);fs.append(idx)
   ms=[]
   for k in sizes[2:]:
    idx=0
    for i in range(k):v,p=self.leb(p);idx+=v;flags,p=self.leb(p);co,p=self.leb(p);ms.append((idx,flags,co))
   yield self.types[c],fs,ms
 def code(self,co):return memoryview(self.b)[co+16:co+16+2*self.u4(co+12)].cast('H')
def width(c,i):
 op=c[i]&255
 if op==0:
  k=c[i]>>8
  if k==1:return 4+2*c[i+1]
  if k==2:return 2+4*c[i+1]
  if k==3:return 4+(c[i+1]*(c[i+2]|c[i+3]<<16)+1)//2
  return 1
 if op in (2,5,8,0x13,0x15,0x16,0x19,0x1a,0x1c,0x1f,0x20,0x22,0x23,0x29,0xfe,0xff) or 0x2d<=op<=0x3d or 0x44<=op<=0x6d or 0x90<=op<=0xaf or 0xd0<=op<=0xe2:return 2
 if op in (3,6,9,0x14,0x17,0x1b,0x24,0x25,0x26,0x2a,0x2b,0x2c,0xfc,0xfd) or 0x6e<=op<=0x72 or 0x74<=op<=0x78:return 3
 if op==0x18:return 5
 if op in (0xfa,0xfb):return 4
 return 1
def refs(c):
 i=0
 while i<len(c):
  op=c[i]&255;w=width(c,i)
  if i+w>len(c):raise ValueError('width')
  if op==0x1a:yield i,'s',c[i+1]
  elif op==0x1b:yield i,'s',c[i+1]|c[i+2]<<16
  elif 0x52<=op<=0x6d:yield i,'f',c[i+1]
  elif 0x6e<=op<=0x72 or 0x74<=op<=0x78 or op in (0xfa,0xfb):yield i,'m',c[i+1]
  elif op==0x14:yield i,'int',c[i+1]|c[i+2]<<16
  i+=w

ROOT=pathlib.Path(__file__).resolve().parents[1]
PIN="373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846"
SIZE=258786583
CORE={
 ("LX/0SR3;","invoke","","Ljava/lang/Object;"),
 ("LX/0JNk;","invoke","","Ljava/lang/Object;"),
 ("LX/01EA;","A02","LX/0Nfo;LX/00k0;LX/0IBA;LX/05Jz;LX/01Eg;","LX/05Kx;"),
 ("LX/0DvZ;","A02","Lcom/instagram/common/session/UserSession;","Z"),
 ("LX/06za;","Bwj","I","Ljava/lang/Object;"),
 ("LX/06za;","A08","LX/06za;[I","V"),
 ("LX/0A5C;","A07","LX/04eU;LX/0MGz;","Ljava/util/ArrayList;"),
 ("LX/09Tw;","Dz0","I","Landroid/view/View;"),
}
KEY=0xdf82522e

def verify(apk):
 if apk.stat().st_size!=SIZE:raise ValueError('unsupported exact IG459 APK')
 with apk.open('rb') as stream:
  if hashlib.file_digest(stream,'sha256').hexdigest()!=PIN:raise ValueError('unsupported exact IG459 APK')
 records={}; data=set(); configs=set(); fields=set(); writer_sites=[]
 with zipfile.ZipFile(apk) as z:
  names=[n for n in z.namelist() if re.fullmatch(r'classes\d*\.dex',n)]
  if len(names)!=32 or len(set(names))!=32:raise ValueError('DEX roster mismatch')
  if z.testzip() is not None:raise ValueError('ZIP integrity failed')
  for name in names:
   d=Dex(z.read(name)); cache_fields={i for i,f in enumerate(d.fields) if f==('LX/06zk;','A3U','Ljava/lang/Boolean;')}
   for cl,fs,ms in d.defs():
    fields.update(d.fields[i] for i in fs if cl in {'LX/06t5;','LX/0SR3;','LX/0JNk;','LX/0AK4;','LX/06za;','LX/06zk;','LX/0A5C;','Lcom/instagram/clips/intf/ClipsViewerConfig;','LX/09Tw;'})
    for idx,flags,off in ms:
     if not off:continue
     m=d.methods[idx]
     is_data=m[1:]==('CmZ','I','Ljava/lang/Boolean;');is_config=m[1:]==('BDO','J','Z')
     if is_data:data.add(cl[1:-1].replace('/','.'))
     if is_config:configs.add(cl[1:-1].replace('/','.'))
     if m in CORE or is_data or is_config:
      if m in records:raise ValueError('duplicate method '+str(m))
      c=d.code(off);rr=list(refs(c));records[m]={'dex':name,'access':flags,'code_sha256':hashlib.sha256(c.tobytes()).hexdigest()}
      if m[0] in ('LX/0SR3;','LX/0JNk;','LX/01EA;') and m[1] in ('invoke','A02'):
       if not any(k=='int' and v==KEY for _,k,v in rr):raise ValueError('missing predicate key '+str(m))
       if not any(k=='m' and d.methods[v]==('LX/0ApC;','CmZ','I','Ljava/lang/Boolean;') for _,k,v in rr):raise ValueError('missing nullable predicate invoke '+str(m))
      if m[0]=='LX/0A5C;' and not {'PLAYBACK_CONTROLS','UNSAVE'}<={d.fields[v][1] for _,k,v in rr if k=='f' and 'MediaOption$Option' in d.fields[v][0]}:raise ValueError('menu fingerprint changed')
      if m[0]=='LX/09Tw;' and not any(k=='s' and 'ClipsViewPagerImpl_getViewAtIndex' in d.strings[v] for _,k,v in rr):raise ValueError('pager anchor changed')
     if cache_fields:
      c=d.code(off);raw=c.tobytes()
      if any(struct.pack('<H',k) in raw for k in cache_fields):
       for pos,kind,val in refs(c):
        if kind=='f' and val in cache_fields and (c[pos]&255) in (0x5b,0x69):writer_sites.append({'dex':name,'method':list(m),'offset':pos})
 if not CORE<=records.keys():raise ValueError('core method missing')
 expected_fields={('LX/0SR3;','$t','I'),('LX/0SR3;','A02','Ljava/lang/Object;'),('LX/0SR3;','A03','Ljava/lang/Object;'),('LX/06t5;','A01','LX/0ApC;'),('LX/0AK4;','A0w','LX/00k0;'),('LX/0JNk;','$t','I'),('LX/06za;','A09','LX/06zk;'),('LX/06zk;','A3U','Ljava/lang/Boolean;'),('LX/0A5C;','A0I','Lcom/instagram/clips/intf/ClipsViewerConfig;'),('Lcom/instagram/clips/intf/ClipsViewerConfig;','A00','Lcom/instagram/clips/intf/ClipsViewerSource;')}
 if not expected_fields<=fields:raise ValueError('missing fields '+str(expected_fields-fields))
 binding=(ROOT/'app/src/main/java/com/mikeyphw/instaactions/R1CRCA03Bindings.java').read_text()
 for var,actual in [('DATA_OWNERS',data),('CONFIG_OWNERS',configs)]:
  declared=set(re.findall(r'"([^"]+)"',re.search(var+r'=\{(.*?)\};',binding,re.DOTALL).group(1)))
  if actual!=declared:raise ValueError(var+' mismatch '+str(actual^declared))
 return {'apk_sha256':PIN,'dex_count':len(names),'methods':[dict(signature=list(k),**v) for k,v in sorted(records.items())],'cache_write_sites':sorted(writer_sites,key=lambda x:(x['dex'],x['method'],x['offset'])),'data_owners':sorted(data),'config_owners':sorted(configs)}

if __name__=='__main__':
 p=argparse.ArgumentParser();p.add_argument('--base-apk',type=pathlib.Path,required=True);p.add_argument('--write-inventory',type=pathlib.Path);a=p.parse_args();result=verify(a.base_apk)
 if a.write_inventory:a.write_inventory.write_text(json.dumps(result,indent=2,sort_keys=True)+'\n')
 else:
  expected=json.loads((ROOT/'config/rca03-ig459-inventory.json').read_text());assert result==expected,'Exact DEX inventory differs'
 print('INA_RCA03_IG459_DEX_PASS methods='+str(len(result['methods']))+' cache_writes='+str(len(result['cache_write_sites'])))
