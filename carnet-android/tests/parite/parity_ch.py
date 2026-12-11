import json, subprocess, http.server, threading, functools, re, random, datetime as D
import xml.etree.ElementTree as ET
from playwright.sync_api import sync_playwright
random.seed(3)
src=open("/home/claude/poc/carnet.html").read()
tail="bkInit().then(amAuto);\n})();"
open("site/carnet.html","w").write(src.replace(tail,"bkInit().then(amAuto);\nwindow.__c={mesChart:mesChart,barChart:barChart,rhrChart:rhrChart};\n})();"))
def ser(n,gaps,single=False):
    s=[]
    for i in range(n):
        s.append(None if (gaps and i%gaps==gaps-1) else 100+int(40*abs(((i*7)%23)-11)/11)+random.randint(0,3))
    if single and n>6: s[3]=None;s[4]=130;s[5]=None
    return s
meas=[
 {"it":{"kind":"guided","bin":5,"dur":3000,"s":ser(600,0),"zone":{"easy":[138,152],"hard":[176,186]},"ph":[[0,5,"Préparation",""],[5,905,"Échauffement","easy"],[905,1145,"Intervalle 1","hard"],[1145,1325,"Récupération 1","easy"],[1325,1565,"Intervalle 2","hard"],[1565,3000,"Retour au calme","easy"]]},"h":150},
 {"it":{"kind":"guided","bin":5,"dur":4500,"s":ser(900,7,True),"zone":{"easy":[138,152],"hard":[176,186]},"ph":[[0,4500,"Allure calme","easy"]]},"h":150},
 {"it":{"kind":"guided","bin":5,"dur":1200,"s":ser(240,9),"zone":{"easy":[138,152]},"ph":[[0,1200,"Allure calme","easy"],[600,None,"x","hard"]]},"h":110},
 {"it":{"kind":"ramp","bin":5,"dur":900,"xmax":960,"s":ser(180,0),"ph":[[0,120,"Échauffement",""],[120,240,"Palier 1",150],[240,300,"Palier 2",170]]},"h":150},
 {"it":{"kind":"ramp","bin":5,"dur":300,"xmax":0,"s":ser(20,5),"ph":[]},"h":110},
 {"it":{"kind":"guided","bin":5,"dur":100,"s":[],"zone":{},"ph":[]},"h":110},
]
bars=[[{"label":"C1","p":300,"d":280},{"label":"C2","p":300,"d":120.5},{"label":"Récup.","p":135,"d":0}],[{"label":"C1","p":10,"d":0}],[{"label":"A","p":610,"d":700},{"label":"B","p":0,"d":0}]]
def pts(start,n,skip,alt):
    o=[];d=D.date.fromisoformat(start)
    for i in range(n):
        if skip==0 or i%skip!=skip-1: o.append({"date":(d+D.timedelta(days=i)).isoformat(),"v":50+((i*5)%7)-3+(0.5 if i%4==0 else 0),"pos":"assis" if (i//alt)%2 else "allonge"})
    return o
rhr=[{"pts":pts("2026-11-10",30,6,9),"from":"2026-11-10","to":"2026-12-09","base":{"v":50.3}},
     {"pts":pts("2026-06-01",170,4,10)[::3],"from":"2026-06-01","to":"2026-11-18","base":None},
     {"pts":pts("2026-12-01",1,0,1),"from":"2026-12-01","to":"2026-12-01","base":{"v":52}},
     {"pts":pts("2026-10-01",60,0,5)[:12]+pts("2026-11-20",10,0,5),"from":"2026-10-01","to":"2026-11-30","base":{"v":49}}]
json.dump({"measured":meas,"bars":bars,"rhr":rhr},open("ch_cases.json","w"))
subprocess.run("rm -rf outc && mkdir outc && javac -d outc /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Json.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Rules.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/ChartPrims.java DumpCh.java 2>&1 | grep -v Picked",shell=True)
r=subprocess.run("java -cp outc app.carnet.c9j.DumpCh ch_cases.json ch_java.json 2>&1 | grep -v Picked",shell=True,capture_output=True,text=True); print(r.stdout[:1200])
J=json.load(open("ch_java.json"))
H=functools.partial(http.server.SimpleHTTPRequestHandler,directory="/tmp/c9/site"); H.log_message=lambda *a:None
sv=http.server.ThreadingHTTPServer(("127.0.0.1",8734),H); threading.Thread(target=sv.serve_forever,daemon=True).start()
JS=[]
with sync_playwright() as p:
    b=p.chromium.launch(); pg=b.new_page(); pg.clock.install(time="2026-12-10T12:00:00")
    pg.goto("http://127.0.0.1:8734/carnet.html"); pg.wait_for_timeout(400)
    for m in meas: JS.append(pg.evaluate("([it,h])=>window.__c.mesChart(it,h)",[m["it"],m["h"]]))
    for r_ in bars: JS.append(pg.evaluate("(rows)=>window.__c.barChart(rows)",r_))
    for r_ in rhr: JS.append(pg.evaluate("(o)=>window.__c.rhrChart(o.pts,o.from,o.to,o.base)",r_))
    b.close()
def canon(s):
    s=re.sub(r' xmlns="[^"]*"','',s); s=re.sub(r'<title>.*?</title>','',s)
    root=ET.fromstring(s.replace('&nbsp;',' ')); out=[]
    for e in root:
        a={k:v for k,v in e.attrib.items() if k in ('x1','y1','x2','y2','x','y','width','height','cx','cy','r','d','points','text-anchor')}
        out.append((e.tag,a,(e.text or '').strip()))
    return out
bad=0;n=0
def eqnum(a,b):
    try: return abs(float(a)-float(b))<=1e-6*max(1,abs(float(a)))
    except: return a==b
for i,(a,b_) in enumerate(zip(JS,J)):
    ca,cb=canon(a),canon(b_)
    if len(ca)!=len(cb): print("longueur",i,len(ca),len(cb)); bad+=1; continue
    for x,y in zip(ca,cb):
        n+=1
        ok = x[0]==y[0] and x[2]==y[2] and set(x[1])-{'text-anchor'}==set(y[1])-{'text-anchor'}
        if ok:
            for k in x[1]:
                if k in ('d','points'):
                    ta=re.findall(r'-?\d+\.?\d*(?:e[+-]?\d+)?',x[1][k]); tb=re.findall(r'-?\d+\.?\d*(?:e[+-]?\d+)?',y[1][k])
                    ok = ok and len(ta)==len(tb) and all(eqnum(u,v) for u,v in zip(ta,tb)) and re.sub(r'[-\d.e+ ,]','',x[1][k])==re.sub(r'[-\d.e+ ,]','',y[1][k])
                elif k=='text-anchor': ok = ok and (x[1][k]==y[1].get(k,'start'))
                else: ok = ok and eqnum(x[1][k],y[1][k])
        if not ok:
            bad+=1
            if bad<=6: print("ECART",i,x,y)
print("graphiques:",len(JS),"éléments comparés:",n,"écarts:",bad)
