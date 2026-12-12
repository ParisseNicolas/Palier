import json, subprocess, random, math, http.server, threading, functools, datetime as D
from playwright.sync_api import sync_playwright
TODAY=D.date(2026,12,2)
def dd(n): return (TODAY+D.timedelta(days=n)).isoformat()
B7=int(D.datetime(2026,12,2,7,30,0,tzinfo=D.timezone.utc).timestamp()*1000)
B12=int(D.datetime(2026,12,2,12,0,0,tzinfo=D.timezone.utc).timestamp()*1000)
def hrv(ln,hr,pos): return {'rmssd':round(math.exp(ln),1),'ln':ln,'hr':hr,'pos':pos,'at':'x','beats':100,'artPct':1}
def seed(today_hrv=False,week=True):
  W={}
  if week:
    for k,(ln,hr,pos) in {-1:(3.6,52,'allonge'),-2:(3.8,50,'allonge'),-3:(3.7,51,'assis'),-4:(3.9,49,'allonge'),-6:(3.5,53,'assis'),-7:(3.0,60,'allonge'),-9:(3.2,58,'assis')}.items(): W[dd(k)]={'hrv':hrv(ln,hr,pos),'sleep':7}
  if today_hrv: W[dd(0)]={'hrv':hrv(3.4,55,'allonge'),'sleep':6.5}
  return {"v":1,"settings":{},"maxes":{},"wellness":W,"fcmaxHist":[{"date":"2026-11-20","value":180,"src":"saisie"}],"plan":{"id":"p1","start":dd(-2),"base":None,"order":["c5","c3","c531","rec"],"adj":None}}
def pack(hr,rr_ms,ct=None,hr16=False,energy=False):
  fl=(1 if hr16 else 0)|(8 if energy else 0)|(16 if rr_ms else 0)
  if ct is True: fl|=6
  elif ct is False: fl|=4
  b=[fl]+([hr&255,hr>>8] if hr16 else [hr])+([0x12,0x34] if energy else [])
  for r in rr_ms:
    u=int(round(r*1024/1000)); b+=[u&255,u>>8]
  return b
def beats(seed_,t1=170,period=1.0,hr=60,art=0.0,drop=(),ct_false=(),nrr=lambda r:1,hr16=False,energy=False,outl=0.0):
  rnd=random.Random(seed_); ev=[]; t=0.9
  while t<=t1:
    if not any(a<=t<b for a,b in drop):
      k=nrr(rnd); rr=[]
      for _ in range(k):
        v=1000+rnd.gauss(0,35)
        if rnd.random()<outl: v=rnd.choice([250,2300,1500,500])
        rr.append(v)
      ct=False if any(a<=t<b for a,b in ct_false) else (True if rnd.random()<0.5 else None)
      ev.append([int(round(t*1000/250))*250,pack(hr,rr,ct,hr16,energy)])
    t+=period
  return ev
S=[]
def add(name,state,evs,end,base=B7,pos='allonge',**k): S.append(dict(name=name,state=state,events=evs,endMs=end*1000,base=base,today=dd(0),pos=pos,**k))
add('normal',seed(),beats(1),170)
add('assis-energie',seed(),beats(2,energy=True),170,pos='assis')
add('hr16',seed(),beats(3,hr16=True,hr=62),170)
add('hors-creneau',seed(),beats(4),170,base=B12)
add('remplace-existant',seed(today_hrv=True),beats(5),170)
add('sans-semaine',seed(week=False),beats(6),170)
add('artefacts',seed(),beats(7,outl=0.09),170)
add('artefacts-limite',seed(),beats(8,outl=0.045),170)
add('trou-signal',seed(),beats(9,drop=[(100,110)]),170)
add('aucune-donnee',seed(),[],60)
add('contact-perdu-court',seed(),beats(10,ct_false=[(95,98)]),170)
add('contact-perdu-long',seed(),beats(11,ct_false=[(95,125)]),170)
add('peu-de-battements',seed(),beats(12,nrr=lambda r:1 if r.random()<0.35 else 0),170)
add('deux-rr',seed(),beats(13,nrr=lambda r:r.choice([0,1,2,2])),170)
add('trop-court',seed(),beats(14,t1=130),170)
rnd=random.Random(99); rrs=[]
for k in range(120):
  n=rnd.choice([0,1,2,5,29,30,31,60,61,90,200]); base=rnd.choice([400,600,800,1000,1300]); jit=rnd.choice([0,5,30,80,200])
  a=[max(100,base+rnd.gauss(0,jit)) for _ in range(n)]
  for _ in range(rnd.choice([0,0,1,3,8])):
    if a: a[rnd.randrange(len(a))]=rnd.choice([100,250,299.9,300,2000,2001,3000,base*1.25,base*0.79])
  rrs.append([round(x,6) for x in a])
rrs+= [[1000]*70,[1000,1000],[500,1500,500,1500]*20,[800]*3]
INIT='''
const RD=Date; window.NOW=%d; window.Date=class extends RD{constructor(...a){ if(a.length===0) super(window.NOW); else super(...a)} static now(){return window.NOW}};
window.__iv=[]; window.setInterval=(f,ms)=>{ __iv.push([f,ms]); return __iv.length }; window.clearInterval=()=>{};
const ch=new EventTarget(); ch.startNotifications=async()=>{}; const dev=new EventTarget();
dev.gatt={async connect(){return {getPrimaryService:async()=>({getCharacteristic:async()=>ch})}},disconnect(){}};
Object.defineProperty(navigator,"bluetooth",{value:{requestDevice:async()=>dev},configurable:true});
Object.defineProperty(navigator,"wakeLock",{value:{request:async()=>({release(){}})},configurable:true});
window.sendB=(bytes)=>{ch.value=new DataView(new Uint8Array(bytes).buffer);ch.dispatchEvent(new Event("characteristicvaluechanged"))};
'''
LOOP='''
async (sc) => {
  const sleep=ms=>new Promise(r=>setTimeout(r,ms)), q=s=>document.querySelector(s), T=window.__t;
  window.NOW=sc.base;
  location.hash='matin'; await sleep(60);
  if(sc.pos==='assis') q('[data-act=am-pos][data-pos=assis]').click();
  q('[data-act=am-start]').click(); await sleep(80);
  const am=T.am;
  const evs=sc.events; let ei=0, snaps=[], fail=null, done=false;
  const iv=()=>{ const l=window.__iv.filter(x=>x[1]===250); return l.length?l[l.length-1][0]:null };
  for(let step=250; step<=sc.endMs && !done; step+=250){
    window.NOW=sc.base+step;
    while(ei<evs.length && evs[ei][0]<=step){ sendB(evs[ei][1]); ei++ }
    const f=iv(); if(f && am.phase!=='intro' && am.phase!=='result') f();
    if(am.phase==='intro'||am.phase==='result'){ done=true; break }
    if(am.phase==='measure' && step%5000===0){ const a=document.getElementById('am-arc'), p=document.getElementById('am-phase'); snaps.push({t:step,phase:p?p.textContent:null,off:a?parseFloat(a.style.strokeDashoffset):null}) }
  }
  const out={snaps,fail:null};
  const al=q('#am [role=alert]'); 
  if(am.phase==='result'){ out.save=am.result.save; out.hrv=am.result.hrv; const w=T.amWeek(am.result.hrv.pos); out.week={n:w.n,ln:w.ln,hr:w.hr}; const b=q('[data-act=am-save]'); if(b) b.click() }
  else out.fail = al ? al.textContent : '(aucune fin)';
  out.state=localStorage.getItem('carnet9j-v1');
  return out;
}
'''
STATS='''
(rrs)=>rrs.map(rr=>{ const s=window.__t.amStats(rr); return {beats:s.beats,kept:s.kept,pairs:s.pairs,artPct:s.artPct,hr:s.hr,rmssd:s.rmssd,ln:s.ln,seconds:s.seconds,check:window.__t.amCheck(s)} })
'''
H=functools.partial(http.server.SimpleHTTPRequestHandler,directory='/tmp/c9/s3/site'); H.log_message=lambda *a:None
sv=http.server.ThreadingHTTPServer(('127.0.0.1',8795),H); threading.Thread(target=sv.serve_forever,daemon=True).start()
site=[]
with sync_playwright() as p:
  b=p.chromium.launch()
  for sc in S:
    c=b.new_context(viewport={'width':390,'height':844}); c.add_init_script(INIT%sc['base'])
    c.add_init_script('localStorage.setItem("carnet9j-v1",%s)'%json.dumps(json.dumps(sc['state'])))
    g=c.new_page(); errs=[]; g.on('pageerror',lambda e:errs.append(str(e)))
    g.goto('http://127.0.0.1:8795/carnet.html#seance'); g.wait_for_timeout(300)
    try: site.append(g.evaluate(LOOP,{k:sc[k] for k in ('events','endMs','base','pos')}))
    except Exception as e: print('ERREUR site',sc['name'],str(e)[:300]); site.append(None)
    if errs: print('erreurs JS',sc['name'],errs[:2])
    c.close()
  c=b.new_context(); g=c.new_page(); g.goto('http://127.0.0.1:8795/carnet.html#seance'); g.wait_for_timeout(300)
  sstats=g.evaluate(STATS,rrs); b.close()
json.dump({'scen':S,'rrs':rrs},open('/tmp/c9/s4/morning_in.json','w'))
subprocess.run("rm -rf /tmp/c9/s4/outm && mkdir -p /tmp/c9/s4/outm && javac -cp /tmp/h9t/apk/android34.jar -d /tmp/c9/s4/outm /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/{Json,Data,Rules,Actions,Series,Guided,Ramp,Pause,Morning,Belt}.java /tmp/c9/RunMorning.java 2>&1 | grep -v 'Picked\\|Note'",shell=True,executable='/bin/bash')
r=subprocess.run("java -cp /tmp/c9/s4/outm:/tmp/h9t/apk/android34.jar app.carnet.c9j.RunMorning /tmp/c9/s4/morning_in.json /tmp/c9/s4/morning_java.json 2>&1 | grep -v Picked",shell=True,capture_output=True,text=True); print(r.stdout[:1500])
J=json.load(open('/tmp/c9/s4/morning_java.json'))
n=0;bad=0
def eq(a,b,path,d):
  global n
  if isinstance(a,dict) and isinstance(b,dict):
    for k in a:
      if k not in b: d.append(f'{path}.{k} absent Java')
      else: eq(a[k],b[k],f'{path}.{k}',d)
    for k in b:
      if k not in a: d.append(f'{path}.{k} absent site')
  elif isinstance(a,list) and isinstance(b,list):
    if len(a)!=len(b): d.append(f'{path} longueur {len(a)}/{len(b)}')
    for i,(x,y) in enumerate(zip(a,b)): eq(x,y,f'{path}[{i}]',d)
  else:
    n+=1
    if isinstance(a,(int,float)) and isinstance(b,(int,float)) and not isinstance(a,bool):
      tol=2e-3 if path.endswith('.off') else 0
      if abs(a-b)>tol: d.append(f'{path}: site {a!r} Java {b!r}')
    elif a!=b: d.append(f'{path}: site {a!r} Java {b!r}')
for sc,a,b in zip(S,site,J['scen']):
  d=[]
  if a is None: print('SITE EN ECHEC',sc['name']); bad+=1; continue
  eq(a,b,sc['name'],d)
  print(('OK  ' if not d else 'ECART ')+sc['name'],'|',('échec : '+a['fail'][:60]) if a['fail'] else 'mesure '+json.dumps(a['hrv']['rmssd'])+' ms, save='+str(a['save']),'| instantanés',len(a['snaps']))
  for x in d[:8]: print('    ',x)
  bad+=len(d)
d=[]; eq(sstats,J['stats'],'stats',d)
print('stats sur',len(rrs),'séries RR :', 'OK' if not d else 'ECARTS'); [print('    ',x) for x in d[:8]]; bad+=len(d)
print('valeurs comparées',n,'écarts',bad)
