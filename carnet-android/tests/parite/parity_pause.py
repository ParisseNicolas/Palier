import json, subprocess, http.server, threading, functools, re, datetime as D
from playwright.sync_api import sync_playwright
TODAY='2026-12-10'
def dd(n): return (D.date.fromisoformat(TODAY)+D.timedelta(days=n)).isoformat()
def logs(pid,cycles):
  L={}
  for c in range(cycles):
    for i,d in enumerate(['J1','J2','J3','J4','J5','J6','J7','J8','J9']):
      k='f' if d in('J1','J2','J4','J5','J7','J8') else 'c'
      if (c*9+i)%3==0: L[f'{pid}|{c}|{d}|{k}']={'done':True,'date':dd(-50+c*9+i),'note':'x'}
      elif (c*9+i)%5==0: L[f'{pid}|{c}|{d}|{k}']={}
      elif (c*9+i)%4==0: L[f'{pid}|{c}|{d}|{k}']={'done':False,'minutes':20}
  L['other|0|J1|f']={'done':True}
  return L
def fx(start,order,maxes=True,red=5):
  st={'v':1,'settings':{'pauseReduce':red},'maxes':({'squat':140,'ohp':60,'pull':90,'dead':180.5,'row':85,'bench':95.5} if maxes else {}),
      'plan':{'id':'p1','start':dd(start),'base':None,'order':order,'adj':None},'logs':logs('p1',len(order)),'pauses':[{'date':dd(-100),'days':3,'type':'shift'}],'archive':[],'archiveLogs':[]}
  return st
ORD=['c5','c3','c531','rec']; ORD2=['rec','c5','c3','c531','rec']
FX={'A':fx(-3,ORD),'B':fx(-12,ORD),'C':fx(-40,ORD2),'D':fx(-70,ORD),'E':fx(-20,ORD2,maxes=False),'F':fx(-85,ORD2,red=7.5),'G':fx(-30,ORD,red=0),'H':fx(5,ORD)}
TYPES=['shift','cycleJ1','back','recup']
NS=[1,2,3,7,8,14,15,28,29,60,200,365]
cases=[]
for fk,st in FX.items():
  for n in NS:
    for t in TYPES: cases.append({'fx':fk,'state':st,'n':n,'type':t,'apply': (n in (3,15,60) )})
src=open('/home/claude/poc/carnet.html').read()
H=functools.partial(http.server.SimpleHTTPRequestHandler,directory='/home/claude/poc'); H.log_message=lambda *a:None
sv=http.server.ThreadingHTTPServer(('127.0.0.1',8794),H); threading.Thread(target=sv.serve_forever,daemon=True).start()
site=[]; now=None
with sync_playwright() as p:
  b=p.chromium.launch()
  cache={}
  def mkpage(cs):
    ctx=b.new_context(); ctx.add_init_script("localStorage.setItem('carnet9j-v1',%s)"%json.dumps(json.dumps(cs['state'])))
    pg=ctx.new_page(); pg.clock.install(time=TODAY+'T12:00:00'); pg.clock.set_fixed_time(TODAY+'T12:00:00')
    pg.goto('http://127.0.0.1:8794/carnet.html#plan'); pg.wait_for_timeout(120); return ctx,pg
  for cs in cases:
    if cs['apply']: ctx,pg=mkpage(cs)
    else:
      if cs['fx'] not in cache: cache[cs['fx']]=mkpage(cs)
      ctx,pg=cache[cs['fx']]
    now=pg.evaluate('Date.now()')
    r={'err':None}
    if pg.evaluate("!document.getElementById('pause-days')"): r['err']='pas de panneau'; site.append(r); continue
    pg.evaluate("(n)=>{document.getElementById('pause-days').value=String(n)}",cs['n'])
    pg.evaluate("()=>document.querySelector('[data-act=pause-calc]').click()")
    if pg.evaluate("!document.querySelector('[data-act=pause-type]')"):
      r['msg']=pg.evaluate("document.getElementById('pause-prev').innerText"); r['lines']=None; r['def']=None
      if cs['apply']: ctx.close()
      site.append(r); continue
    pg.evaluate("(t)=>{var s=document.querySelector('[data-act=pause-type]');s.value=t;s.dispatchEvent(new Event('change',{bubbles:true}))}",cs['type'])
    r['lines']=pg.evaluate("()=>Array.from(document.querySelectorAll('#pause-prev .steps li')).map(x=>x.innerText)")
    r['def']=pg.evaluate("()=>{var x=Array.from(document.querySelectorAll('[data-act=pause-type] option')).filter(o=>o.textContent.indexOf('(proposé)')>=0)[0];return x?x.value:null}")
    if cs['apply']:
      pg.evaluate("()=>document.querySelector('[data-act=pause-apply]').click()"); pg.wait_for_timeout(30)
      r['state']=pg.evaluate("localStorage.getItem('carnet9j-v1')"); ctx.close()
    site.append(r)
  b.close()
json.dump({'now':now,'today':TODAY,'cases':cases},open('/tmp/c9/s4/pause_in.json','w'))
subprocess.run("rm -rf /tmp/c9/s4/outp && mkdir -p /tmp/c9/s4/outp && javac -d /tmp/c9/s4/outp /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/{Json,Data,Rules,Actions,Series,Guided,Ramp,Pause}.java /tmp/c9/DumpPause.java 2>&1 | grep -v Picked",shell=True,executable='/bin/bash')
r=subprocess.run("java -cp /tmp/c9/s4/outp app.carnet.c9j.DumpPause /tmp/c9/s4/pause_in.json /tmp/c9/s4/pause_java.json 2>&1 | grep -v Picked",shell=True,capture_output=True,text=True); print(r.stdout[:1500])
J=json.load(open('/tmp/c9/s4/pause_java.json'))
norm=lambda s: re.sub(r'\b1er\b','1',s)
bad=0;n=0;pv=0;ap=0
for cs,s,j in zip(cases,site,J):
  tag=f"{cs['fx']} n={cs['n']} {cs['type']}"
  if s.get('msg') is not None:
    n2=1
    if cs['fx']!='H' or 'commence le' not in s['msg']: bad+=1; print('MESSAGE inattendu',tag,s['msg'])
    continue
  if s.get('err'): print('SITE',tag,s['err']); bad+=1; continue
  sl=s['lines']; jl=[norm(x) for x in j['lines']]; sl=[norm(x) for x in sl]
  n+=1
  if sl!=jl: bad+=1; print('ECART lignes',tag); print('  site',sl); print('  java',jl)
  pv+=len(sl)
  if s['def']!=j['def']: bad+=1; print('ECART type propose',tag,s['def'],j['def'])
  if 'state' in s:
    ap+=1
    m=lambda x: x
    if s['state']!=j['state']: bad+=1; print('ECART état',tag); 
print('cas',len(cases),'aperçus comparés',n,'lignes',pv,'états comparés après application',ap,'écarts',bad)
