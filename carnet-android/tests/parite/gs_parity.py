import json, subprocess, random, sys, http.server, threading, functools, datetime as D
from playwright.sync_api import sync_playwright
sys.path.insert(0,'/tmp/h9t')
TODAY=D.date(2026,12,2)
def dd(n): return (TODAY+D.timedelta(days=n)).isoformat()
def seed(start,fc=True,**kw):
  W={dd(n):{'hrv':{'rmssd':40,'ln':3.7,'hr':50,'pos':'allonge'}} for n in range(-10,0)}
  s={"v":1,"settings":{},"maxes":{},"wellness":W,"fcmaxHist":([{"date":"2026-11-20","value":180,"src":"saisie"}] if fc else []),
     "plan":{"id":"p1","start":dd(start),"base":None,"order":["c5","c3","c531","rec"],"adj":None}}
  s.update(kw); return s
B=1796212800000+123456
INIT='''
const RD=Date; window.NOW=%d; window.Date=class extends RD{constructor(...a){ if(a.length===0) super(window.NOW); else super(...a)} static now(){return window.NOW}};
window.setInterval=()=>0;
const ch=new EventTarget(); ch.startNotifications=async()=>{}; const dev=new EventTarget();
dev.gatt={async connect(){return {getPrimaryService:async()=>({getCharacteristic:async()=>ch})}},disconnect(){}};
Object.defineProperty(navigator,"bluetooth",{value:{requestDevice:async()=>dev},configurable:true});
Object.defineProperty(navigator,"wakeLock",{value:{request:async()=>({release(){}})},configurable:true});
window.sendHR=(hr,ct)=>{ch.value=new DataView(new Uint8Array(ct===false?[4,hr]:[16,hr]).buffer);ch.dispatchEvent(new Event("characteristicvaluechanged"))};
window.SpeechSynthesisUtterance=class{constructor(t){this.text=t}};
window.SP=[]; window.STEP=0;
Object.defineProperty(window,"speechSynthesis",{value:{getVoices:()=>[],addEventListener(){},cancel(){SP.push([STEP,'CANCEL'])},speak(u){ if(u.volume===0) return; SP.push([STEP,u.text])}},configurable:true});
window.LASTDRAFT=null; const _si=Storage.prototype.setItem; Storage.prototype.setItem=function(k,v){ if(k==='carnet9j-gs-draft') window.LASTDRAFT=JSON.parse(v); return _si.call(this,k,v)};
'''%B
LOOP='''
async (sc) => {
  const {gsTick,gsJump,rtTick,cardioFor,DAYS,gsStats,gsSer}=window.__t, gs=window.__t.gs, rt=window.__t.rt;
  const sleep=ms=>new Promise(r=>setTimeout(r,ms)), q=s=>document.querySelector(s), guided=sc.mode==='guided';
  window.NOW=sc.base-2000; window.STEP=-2000;
  let info={};
  if(guided){
    if(sc.pick){ let found=false; const S=window.__t;
      const cc=q('[data-act=sel-c]'); cc.value='0'; cc.dispatchEvent(new Event('change',{bubbles:true}));
      for(let d=0;d<9&&!found;d++){ const dsel=q('[data-act=sel-d]'); dsel.value=String(d); dsel.dispatchEvent(new Event('change',{bubbles:true}));
        const cp=S.cardioFor(0,S.DAYS[d]); if(q('[data-act=gs-open]') && (sc.pick==='frac'?cp.type==='frac':(cp.type!=='frac'&&cp.type!=='rien'&&cp.min>0))) found=true }
      if(!found) throw new Error('jour introuvable '+sc.pick) }
    q('[data-act=gs-open]')||(()=>{ throw new Error('pas de bouton gs-open') })();
    q('[data-act=gs-open]').click(); await sleep(30);
    info={kind:gs.kind,min:gs.min,c:gs.c,d:gs.d,planId:gs.planId,date:gs.date,easy:gs.zone.easy||null,hard:gs.zone.hard||null};
    if(sc.belt){ q('[data-act=gs-conn]').click() } else q('[data-act=gs-nobelt]').click();
    await sleep(60);
  } else {
    q('[data-act=rt-open]').click(); await sleep(30); q('[data-act=rt-ack]').click(); q('[data-act=rt-conn]').click(); await sleep(60);
  }
  if(!q('[data-act='+(guided?'gs-go':'rt-go')+']')) throw new Error('pas pret: '+document.body.innerText.slice(0,200));
  const evs=sc.events; let ei=0, ended=false, snaps=[], acted=false;
  const snapG=(t)=>{ if(gs.phase!=='run') return; const g=id=>document.getElementById(id), tx=id=>g(id)?g(id).textContent:null, a=g('gs-arc');
    snaps.push({t,name:tx('gs-name'),fc:tx('gs-fc'),unit:tx('gs-fcu'),clock:tx('gs-clock'),zone:tx('gs-zone'),rest:tx('gs-rest'),hr:tx('gs-hr'),pause:tx('gs-pause'),prev:g('gs-prev')?g('gs-prev').disabled:null,next:g('gs-next')?g('gs-next').disabled:null,off:a?parseFloat(a.style.strokeDashoffset):null}) };
  const snapR=(t)=>{ if(rt.phase!=='run') return; const g=id=>document.getElementById(id); snaps.push({t,name:g('rt-name').textContent,clock:g('rt-clock').textContent,watts:g('rt-watts').textContent,sub:g('rt-sub').textContent,quit:!g('rt-quit').hidden}) };
  for(let step=-2000; step<=sc.endMs && !ended; step+=250){
    window.NOW=sc.base+step; window.STEP=step; acted=false;
    while(ei<evs.length && evs[ei][0]<=step){
      const e=evs[ei++], k=e[1];
      if(k==='hr') sendHR(e[2], e[3]===false?false:undefined);
      else if(step>=0){
        if(guided){
          if(k==='pause') q('[data-act=gs-pause]').click(); else if(k==='next') gsJump(1); else if(k==='prev') gsJump(-1);
          else if(k==='stop'){ q('[data-act=gs-stop]').click(); ended=true }
          acted=true
        } else {
          if(k==='quit') q('[data-act=rt-quit]').click(); else if(k==='stop'){ q('[data-act=rt-stop]').click(); ended=true }
        }
      }
    }
    if(ended) break;
    if(step===0){ q('[data-act='+(guided?'gs-go':'rt-go')+']').click(); await sleep(40) }
    else if(step>0){ if(guided) gsTick(); else rtTick() }
    if(step>=0){
      if(guided){ if(gs.phase==='result'){ ended=true; break } if(step%5000===0||acted) snapG(step) }
      else { if(rt.phase==='result'){ ended=true; break } if(step%5000===0) snapR(step) }
    }
  }
  let sp=SP.slice(); while(sp.length&&sp[sp.length-1][1]==='CANCEL') sp.pop();
  const out={spoken:sp,snaps,info};
  if(guided){
    out.result = gs.result ? {stopped:gs.result.stopped, st:gs.result.st, ser:gs.result.ser, rec:gs.result.rec} : null;
    out.up = !!q('[data-act=gs-fcmax]');
    if(gs.result){ if(sc.validate && out.up) q('[data-act=gs-fcmax]').click(); q('[data-act=gs-save]').click() }
    out.draft=window.LASTDRAFT;
    if(window.LASTDRAFT){ const d=window.LASTDRAFT; gs.end=d.end; out.recovered={st:gsStats(d.acc,d.T), ser:gsSer(d.acc)} }
  } else {
    const r=rt.result; out.result = r ? {stopped:r.stopped,n:r.n,raw:r.raw,best:r.best?{v:r.best.v,T:r.best.T}:null,where:r.where,ser:r.ser,avg:r.avg,dur:r.dur} : null;
    if(r&&r.best&&q('[data-act=rt-save]')) q('[data-act=rt-save]').click();
  }
  out.state=localStorage.getItem('carnet9j-v1');
  return out;
}
'''
def hr_events(f, t0=1, t1=3300, period=1.0, drop=(), badct=(), pre=((-2,62),(-1,64)), jitter=True, seed_=1):
  rnd=random.Random(seed_); ev=[[int(t*1000),'hr',v,None] for t,v in pre]
  t=t0
  while t<=t1:
    if not any(a<=t<b for a,b in drop):
      v=f(t)
      if v is not None:
        ct=False if any(a<=t<b for a,b in badct) else None
        ev.append([int(round(t*1000/250))*250,'hr',v,ct])
    t+=period if not jitter else rnd.choice([0.5,1.0,1.0,1.0,1.5])
  return ev
def acts(*a): return [[int(t*1000),k,None,None] for t,k in a]
def mk(evs): return sorted(evs,key=lambda e:(e[0], e[1]!='hr'))
def noise(t): return ((t*7919)%5)-2
def fracHR(t):
  if t<5: return 60+int(t)
  if t<905: return 95+min(40,int(t/20))+noise(t)
  if t<1145: return 120+noise(t)
  if t<1325: return 140+noise(t)
  if t<1565: return (230 if 1500<=t<1501 else 185+noise(t))
  if t<1745: return 150+noise(t)
  if t<1985: return 165+noise(t)
  if t<2165: return 125
  if t<2405: return 168+noise(t)
  return 120+noise(t)
def easyHR(t):
  if t<300: return 100+int(t/10)
  if t<900: return 138+noise(t)
  if t<1300: return 110
  return 135+noise(t)
def rampHR(t):
  if t<5: return 62
  if t<755: return 90+int((t-5)/12)
  if t<1355: return 150+int((t-755)/20)+noise(t)
  if t<1392: return 182+noise(t)
  return max(95,170-int((t-1392)/5))
S=[]
def add(name,mode,state,evs,end,**kw): S.append(dict(name=name,mode=mode,state=state,events=mk(evs),endMs=int(end*1000),base=B,**kw))
add('frac-complet','guided',seed(-2),hr_events(fracHR,drop=[(1500,1560),(2900,2912)],badct=[(2000,2010)])+acts((400,'next'),(1000,'prev'),(1200,'pause'),(1290,'pause'),(1700,'next'),(2300,'next')),3300,belt=True,pick='frac',validate=True)
add('frac-sans-ceinture-stop','guided',seed(-2),[],1600,belt=False,pick='frac')
add('frac-sans-ceinture-stop2','guided',seed(-2),acts((1500,'stop')),1600,belt=False,pick='frac')
add('frac-saut-prev-next','guided',seed(-2),hr_events(fracHR,seed_=4)+acts((7,'prev'),(30,'next'),(31,'next'),(905.5,'prev'),(1300,'next'),(1310,'prev'),(1313,'prev'),(2600,'stop')),3000,belt=True,pick='frac')
add('facile-complet','guided',seed(-2),hr_events(easyHR,t1=2000,drop=[(1500,1530)],seed_=2)+acts((600,'pause'),(660,'pause')),2100,belt=True,pick='facile')
add('facile-stop-decompte','guided',seed(-2),hr_events(easyHR,t1=10)+acts((3,'stop')),20,belt=True,pick='facile')
add('facile-pause-decompte','guided',seed(-2),hr_events(easyHR,t1=2400,seed_=3)+acts((2,'pause'),(4.5,'pause')),2400,belt=True,pick='facile')
add('frac-sans-fcmax','guided',seed(-2,fc=False),hr_events(fracHR,seed_=5)+acts((1300,'stop')),1400,belt=True,pick='frac')
add('frac-rien-recu','guided',seed(-2),acts((100,'stop')),200,belt=True,pick='frac')
RS=dict(warm=100,first=150,step=15)
rs=lambda **k: seed(-2,rampPrefs=dict(RS,**k))
add('rampe-complete','ramp',rs(),hr_events(rampHR,t1=2100,drop=[(300,320),(900,925)],badct=[(1200,1203)],seed_=6)+[[1000*1385+0,'hr',215,None]],2100)
add('rampe-quit-palier6','ramp',rs(step=10),hr_events(rampHR,t1=2100,seed_=7)+acts((5+750+330,'quit'),(5+750+10,'quit')),2100)
add('rampe-quit-trop-tot','ramp',rs(),hr_events(rampHR,t1=300,seed_=8)+acts((100,'quit')),300)
add('rampe-stop-400','ramp',rs(),hr_events(rampHR,t1=400,seed_=9)+acts((400,'stop')),420)
add('rampe-stop-3s','ramp',rs(),hr_events(rampHR,t1=3,seed_=10)+acts((3,'stop')),10)
json.dump({'scen':S},open('/tmp/c9/s3/scen_in.json','w'))
# ---- site ----
import os
H=functools.partial(http.server.SimpleHTTPRequestHandler,directory='/tmp/c9/s3/site'); H.log_message=lambda *a:None
sv=http.server.ThreadingHTTPServer(('127.0.0.1',8793),H); threading.Thread(target=sv.serve_forever,daemon=True).start()
res=[]
with sync_playwright() as p:
  b=p.chromium.launch()
  for sc in S:
    c=b.new_context(viewport={'width':390,'height':844}); c.add_init_script(INIT)
    c.add_init_script('localStorage.setItem("carnet9j-v1",%s)'%json.dumps(json.dumps(sc['state'])))
    g=c.new_page(); errs=[]; g.on('pageerror',lambda e:errs.append(str(e)))
    g.goto('http://127.0.0.1:8793/carnet.html#'+('test' if sc['mode']=='ramp' else 'seance')); g.wait_for_timeout(300)
    try: r=g.evaluate(LOOP,{k:sc[k] for k in ('mode','events','endMs','base','belt','pick','validate') if k in sc})
    except Exception as e: print('ERREUR site',sc['name'],str(e)[:300]); r=None
    if r and errs: print('erreurs JS',sc['name'],errs)
    res.append(r); c.close()
  b.close()
json.dump(res,open('/tmp/c9/s3/site_out.json','w'))
# renseigner les zones et infos lues sur le site pour Java
for sc,r in zip(S,res):
  if r and sc['mode']=='guided':
    i=r['info']; sc.update(kind=i['kind'],min=i['min'],c=i['c'],d=i['d'],planId=i['planId'],date=i['date'],easy=i['easy'],hard=i['hard'],zone={k:v for k,v in (('easy',i['easy']),('hard',i['hard'])) if v})
json.dump({'scen':S},open('/tmp/c9/s3/scen_in.json','w'))
