import json, subprocess, datetime as D, math, sys, random, http.server, threading, functools, shutil
from playwright.sync_api import sync_playwright
random.seed(7)
def ds(d): return d.isoformat()
# ---------- jeux de données D'EXEMPLE (inventés, aucune donnée personnelle) ----------
def wellness(start, end, skip, alt):
    W = {}; d = start; i = 0
    while d <= end:
        i += 1
        if i % skip != 0:
            hr = 50 + (i * 7 % 9) - 4
            v = f"{hr},5" if i % 11 == 0 else (str(hr) if i % 13 == 0 else hr + 0.0)
            W[ds(d)] = {"hrv": {"rmssd": 40 + i % 7, "ln": 3.7, "hr": v, "pos": ("assis" if (i // alt) % 2 else "allonge")}}
            if i % 17 == 0: W[ds(d)]["sleep"] = 7.5
        elif i % 5 == 0:
            W[ds(d)] = {"rhr": 60}  # ancienne saisie sans hrv
        d += D.timedelta(days=1)
    return W
def logs(pid, order, upto):
    L = {}
    lifts = {"J1": "squat", "J2": "ohp", "J4": "pull", "J5": "dead", "J7": "row", "J8": "bench"}
    for c in range(upto):
        for k, d in enumerate(["J1","J2","J3","J4","J5","J6","J7","J8","J9"]):
            if d in lifts and (c + k) % 4 != 3:
                top = [5,3,5,5][c % 4]
                L[f"{pid}|{c}|{d}|f"] = {"done": True, "sets": [{"reps": top}, {"reps": top}, {"reps": (top - 1 if (c + k) % 3 == 0 else (str(top + 1) if (c+k)%5==0 else top))}]}
            if d in ("J2","J3","J4","J6","J9") and (c + k) % 3 != 0:
                L[f"{pid}|{c}|{d}|c"] = {"done": True, **({"minutes": 25 + k} if k % 2 else {})}
    return L
A = {"v":1,"_exemple":"DONNEES D'EXEMPLE","settings":{"rounding":2.5,"bodyweight":"82,5","rhrThreshold":4},
     "maxes":{"squat":"140","ohp":60,"pull":"100,5","dead":180,"row":"","bench":"92.5"},
     "fcmaxHist":[{"date":"2026-01-15","value":190,"src":"saisie"},{"date":"2026-11-12","value":196,"src":"saisie"},{"date":"2026-12-02","value":193,"src":"test"},{"date":"2026-12-03","value":"x"}],
     "cardioHist":[{"date":"2026-10-10","vo2max":48},{"date":"2026-11-20","vo2max":"50,2"},{"date":"2026-11-25","fcmax":180}],
     "wellness":wellness(D.date(2026,10,1),D.date(2026,12,9),6,9),
     "plan":{"id":"pA","start":"2026-11-02","base":None,"order":["c5","c3","c531","rec"],"adj":None}}
A["logs"]=logs("pA",None,3)
B = json.loads(json.dumps(A)); B["_exemple"]="DONNEES D'EXEMPLE B"
B["settings"].update({"refMode":"tm","tmFactor":"85","bodyweight":"","rounding":"5","rhrThreshold":"3"})
B["plan"]={"id":"pB","start":"2026-11-02","base":{"v":51.2,"pos":"allonge","n":9,"kind":"avant"},"order":["c5","c5","c531","rec"],"adj":{"resume":"2026-11-20","easyDays":9,"easyFrac":0}}
B["logs"]=logs("pB",None,4)
B2 = json.loads(json.dumps(B)); B2["plan"]["adj"]={"resume":"2026-11-20","easyDays":0,"easyFrac":2}; B2["plan"]["base"]=None
C = {"v":1,"settings":{}}
E_ = json.loads(json.dumps(A)); E_["plan"]["start"]="2026-12-01"; E_["wellness"]={ds(D.date(2026,12,1)+D.timedelta(days=i)):{"hrv":{"hr":52+i%3,"pos":"assis"}} for i in range(0,9)}
E_["fcmaxHist"]=[]; E_["logs"]={}
F=json.loads(json.dumps(A)); F["_exemple"]="DONNEES D'EXEMPLE F"; F["settings"]["rhrThreshold"]=3
F["plan"]={"id":"pF","start":"2026-11-02","base":{"v":50,"pos":"allonge","n":9,"kind":"avant"},"order":["c5","c3","c531","rec"],"adj":None}
F["wellness"]={ds(D.date(2026,11,2)+D.timedelta(days=i)):{"hrv":{"hr":57,"pos":"allonge"}} for i in range(0,36)}
F["logs"]={}
for c in range(4):
    top=[5,3,5,5][c]
    for d,l in {"J1":1,"J2":1,"J4":1,"J5":1,"J7":1,"J8":1}.items():
        F["logs"][f"pF|{c}|{d}|f"]={"done":True,"sets":[{"reps":top},{"reps":top},{"reps":top-1}]}
todays=["2026-10-20","2026-11-30","2026-12-10","2027-01-14","2027-02-01","2027-12-20"]
fmtIn=[None,0,1.005,2.5,97.5,-5,-0.5,100,1234.567,0.1+0.2,0.005,0.015,1e-7,123456789.125,-7.25,3.14159,12.345,0.125]
numIn=["100","97,5"," 1 000,5 ","12abc","","abc",".5","-3","1e3","Infinity","0x10","+4",None,5,5.5,True,"1,5,5","  ","٣","3.","-.5","1e","- 3"]
cases={"fixtures":{"A":A,"B":B,"B2":B2,"C":C,"E":E_,"F":F},"todays":todays,"fmtIn":fmtIn,"numIn":numIn}
json.dump(cases,open("cases.json","w"),ensure_ascii=False)
# ---------- Java ----------
subprocess.run("rm -rf out && mkdir out && javac -d out /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Json.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Data.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Rules.java Dump.java 2>&1 | grep -v Picked",shell=True)
r=subprocess.run("java -cp out app.carnet.c9j.Dump cases.json java.json 2>&1 | grep -v Picked",shell=True,capture_output=True,text=True); print(r.stdout[:2000])
J=json.load(open("java.json"))
# ---------- JS (site) ----------
src=open("/home/claude/poc/carnet.html").read()
tail="bkInit().then(amAuto);\n})();"
assert tail in src
patch="""bkInit().then(amAuto);
window.__t={set:function(o){state=merge(defaults(),o);sel=null;},zones:zones,restProfile:restProfile,statusLine:statusLine,baseInfo:baseInfo,cycleStats:cycleStats,alerts:alerts,cardioFor:cardioFor,cardioText:cardioText,asOfFor:asOfFor,dayDate:dayDate,prescription:prescription,liftLabel:liftLabel,cname:cname,order:order,fmt:fmt,num:num,dnum:dnum,dshort:dshort,dlong:dlong,DAYS:DAYS,LIFTS:LIFTS};
})();"""
open("site/carnet.html","w").write(src.replace(tail,patch))
H=functools.partial(http.server.SimpleHTTPRequestHandler,directory="/tmp/c9/site"); H.log_message=lambda *a:None
sv=http.server.ThreadingHTTPServer(("127.0.0.1",8731),H); threading.Thread(target=sv.serve_forever,daemon=True).start()
DUMP="""(function(){var T=window.__t,lifts=['squat','ohp','pull','dead','row','bench'];
function nz(x){return x===undefined||(typeof x==='number'&&!isFinite(x))?null:x}
function Z(z){return {easy:z.easy,hard:z.hard,uth:z.uth,fv:z.fmax?z.fmax.v:null,fd:z.fmax?z.fmax.date:null,fs:(z.fmax&&z.fmax.src!==undefined)?z.fmax.src:null,rv:z.frest?z.frest.v:null,rs:z.frest?z.frest.src:null,rn:z.frest?z.frest.n:null}}
var D={};D.zp=Z(T.zones());var rp=T.restProfile?T.restProfile():null;D.rp=rp?{v:rp.v,n:rp.n}:null;D.status=T.statusLine();
if(window.__plan){var b=T.baseInfo();D.base=b?{v:b.v,pos:b.pos===undefined?null:b.pos,n:b.n,kind:b.kind===undefined?null:b.kind}:null;
var sl=[],stats=[];for(var c=0;c<T.order().length;c++){var s=T.cycleStats(c);sl.push(s);stats.push({c:s.c,start:s.start,end:s.end,fDone:s.fDone,fPlanned:s.fPlanned,delta:s.delta,cPlanned:s.cPlanned,cDone:s.cDone,rhr:s.rhr})}
D.stats=stats;D.alerts=T.alerts(sl);var days=[],presc=[],t=window.__today;
for(var c=0;c<T.order().length;c++){T.DAYS.forEach(function(d){var cp=T.cardioFor(c,d),a=T.asOfFor(c,d);days.push({c:c,d:d,dd:T.dayDate(c,d),type:cp.type,min:cp.min,adj:cp.adj,text:T.cardioText(cp.type,a),z:Z(T.zones(a))})});
lifts.forEach(function(id){var pr=T.prescription(c,id);presc.push({c:c,id:id,sets:pr.map(function(p){return {reps:nz(p.reps),pct:nz(p.pct),kg:nz(p.kg)}}),label:T.liftLabel(id,pr.length?pr[pr.length-1].kg:null),cname:T.cname(c)})})}
D.days=days;D.presc=presc}
return JSON.parse(JSON.stringify(D,function(k,v){return (typeof v==='number'&&!isFinite(v))?null:v}))})()"""
JS={}
with sync_playwright() as p:
    b=p.chromium.launch(); pg=b.new_page(); pg.clock.install(time="2026-12-10T12:00:00")
    errs=[]; pg.on("pageerror",lambda e:errs.append(str(e)))
    pg.goto("http://127.0.0.1:8731/carnet.html"); pg.wait_for_timeout(500)
    for name,fx in cases["fixtures"].items():
        JS[name]={}
        for t in todays:
            pg.clock.set_fixed_time(t+"T12:00:00")
            pg.evaluate("([o,t])=>{window.__t.set(o);window.__plan=!!(o.plan);window.__today=t}",[fx,t])
            JS[name][t]=pg.evaluate(DUMP)
    st=pg.evaluate("""(c)=>{var T=window.__t,o={dates:[],fmt:[],num:[]};
      for(var d=new Date(2026,0,1);d<new Date(2028,0,1);d.setDate(d.getDate()+1)){var s=d.getFullYear()+'-'+('0'+(d.getMonth()+1)).slice(-2)+'-'+('0'+d.getDate()).slice(-2);o.dates.push({s:s,n:T.dnum(s),c:T.dshort(s),l:T.dlong(s)})}
      c.fmtIn.forEach(function(n){o.fmt.push({a:T.fmt(n),b:T.fmt(n,0),c:T.fmt(n,1),d:T.fmt(n,2)})});
      c.numIn.forEach(function(v){var x=T.num(v);o.num.push(isFinite(x)?x:null)});return o}""",cases)
    JS["static"]=st; b.close()
print("erreurs de page:",errs[:3])
# ---------- comparaison ----------
bad=[]; n=[0]
def cmp(a,b,path):
    if isinstance(a,dict) and isinstance(b,dict):
        for k in set(a)|set(b):
            if k not in a or k not in b:
                if (a.get(k) is None) and (b.get(k) is None): continue
                bad.append((path+"."+k,a.get(k,"<absent>"),b.get(k,"<absent>"))); continue
            cmp(a[k],b[k],path+"."+k)
    elif isinstance(a,list) and isinstance(b,list):
        if len(a)!=len(b): bad.append((path+"#len",len(a),len(b))); return
        for i,(x,y) in enumerate(zip(a,b)): cmp(x,y,f"{path}[{i}]")
    else:
        n[0]+=1
        if isinstance(a,(int,float)) and isinstance(b,(int,float)) and not isinstance(a,bool) and not isinstance(b,bool):
            if abs(a-b)>1e-9*max(1,abs(a)): bad.append((path,a,b))
        elif a!=b: bad.append((path,a,b))
for x in JS['static']['dates']: x['l']=x['l'].replace(' 1 ',' 1er ',1)
for fx in JS:
    if fx=='static': continue
    for t in JS[fx]:
        z=JS[fx][t]['zp']
        if z.get('rs') is None and z.get('rv') is not None: z['rs']='30j'
cmp(JS,J,"")
print("valeurs comparées:",n[0],"écarts:",len(bad))
for x in bad[:40]: print(x)
sys.exit(1 if bad else 0)
