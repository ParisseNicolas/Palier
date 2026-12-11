import json, subprocess, sys, http.server, threading, functools
from playwright.sync_api import sync_playwright
TODAY="2026-12-10"
base={"v":1,"settings":{},"maxes":{},"measured":[{"id":"m1","kind":"ramp","date":"2026-12-01","label":"Test rampe","s":[100,110],"ph":[]},{"id":"m2","kind":"guided","date":"2026-12-02","label":"Vélo facile","s":[100],"ph":[]}],
      "wellness":{"2026-12-08":{"hrv":{"hr":50,"pos":"allonge"}}}}
ops=[
 ["setting","rounding","5"],["setting","rounding","abc"],["setting","rounding","-1"],["setting","refMode","tm"],["setting","tmFactor","85,5"],["setting","bodyweight","82,5"],["setting","bodyweight","x"],
 ["max","squat","140"],["max","squat","140"],["max","squat","145,5"],["max","ohp","60"],["max","ohp",""],["max","bench","x"],["max","pull","100"],["max","dead","180"],["max","row","90"],["max","bench","95"],
 ["cardiofield","vo2max","50,5"],["cardiofield","vo2max","50,5"],["cardiofield","vo2max","0"],["cardiofield","vo2max","51"],
 ["pct","c5",1,1,"72"],["pct","c5",1,1,"-3"],["pct","rec",0,0,"4"],
 ["cplan","normal","J3",0,"facile"],["cplan","normal","J3",1,"35"],["cplan","deload","J6",1,"abc"],["cplan","normal","J5",0,"frac"],["cplan","normal","J5",1,"20"],
 ["init","2026-12-01"],["setting","rhrThreshold","3"],["setting","incHaut","1,25"],
 ["setf",1,"J1",0,"reps","5"],["setf",1,"J1",0,"kg","100,5"],["setf",1,"J1",1,"reps","x"],["setf",1,"J1",2,"reps","4"],["fnote",1,"J1","Bonne séance"],
 ["done",1,"J1","f"],["done",1,"J1","f"],["done",1,"J1","f"],
 ["asplanned-f",1,"J2"],["asplanned-f",1,"J1"],
 ["cf",1,"J2","minutes","28"],["cf",1,"J2","rpe","7"],["cf",1,"J2","note","RAS"],["cf",1,"J2","rpe",""],["done",1,"J2","c"],
 ["asplanned-c",1,"J4"],
 ["well","2026-12-10","sleep","7,5"],["well","2026-12-09","sleep","abc"],
 ["fcmax-add","195","2026-12-05"],["fcmax-add","99","2026-12-05"],["fcmax-add","195","2027-01-01"],["fcmax-add","196.5","2026-12-05"],["fcmax-add","200","2026-12-06"],["fcmax-del",0],
 ["del-cardio",0],["del-max",0],["mes-del","m1"],
 ["newmacro","2027-01-05"],
 ["reset-plan"],["init","2026-12-10"],
]
# --- site ---
src=open("/home/claude/poc/carnet.html").read()
import os
os.makedirs("/tmp/c9/site2",exist_ok=True)
open("/tmp/c9/site2/carnet.html","w").write(src)
H=functools.partial(http.server.SimpleHTTPRequestHandler,directory="/tmp/c9/site2"); H.log_message=lambda *a:None
sv=http.server.ThreadingHTTPServer(("127.0.0.1",8732),H); threading.Thread(target=sv.serve_forever,daemon=True).start()
JS=[]
with sync_playwright() as p:
    b=p.chromium.launch(); ctx=b.new_context(); ctx.add_init_script("localStorage.setItem('carnet9j-v1',%s)"%json.dumps(json.dumps(base)))
    pg=ctx.new_page(); errs=[]; pg.on("pageerror",lambda e:errs.append(str(e)))
    pg.clock.install(time=TODAY+"T12:00:00"); pg.clock.set_fixed_time(TODAY+"T12:00:00")
    pg.goto("http://127.0.0.1:8732/carnet.html#profil"); pg.wait_for_timeout(400)
    now=pg.evaluate("Date.now()")
    def ch(sel,val):
        pg.evaluate("([s,v])=>{var e=document.querySelector(s);e.value=v;e.dispatchEvent(new Event('change',{bubbles:true}))}",[sel,val])
    def click(sel): pg.evaluate("(s)=>document.querySelector(s).click()",sel)
    def route(r):
        if pg.evaluate("location.hash")!="#"+r: pg.evaluate("(r)=>{location.hash=r}",r); pg.wait_for_timeout(30)
    def sel_cd(c,d):
        route("seance")
        ch('[data-act=sel-c]',str(c)); ch('[data-act=sel-d]',str(["J1","J2","J3","J4","J5","J6","J7","J8","J9"].index(d)))
    for op in ops:
        k=op[0]
        if k=="setting": route({"rhrThreshold":"suivi","incHaut":"plan","incBas":"plan"}.get(op[1],"profil")); ch(f'[data-act=setting][data-k={op[1]}]',op[2])
        elif k=="max": route("profil"); ch(f'[data-act=max][data-id={op[1]}]',op[2])
        elif k=="cardiofield": route("profil"); ch(f'[data-act=cardiofield][data-f={op[1]}]',op[2])
        elif k=="pct": route("plan"); ch(f'[data-act=pct][data-c={op[1]}][data-s="{op[2]}"][data-k="{op[3]}"]',op[4])
        elif k=="cplan": route("plan"); ch(f'[data-act=cplan][data-w={op[1]}][data-d={op[2]}][data-k="{op[3]}"]',op[4])
        elif k=="init":
            route("plan"); pg.evaluate("(v)=>{document.getElementById('start-date').value=v}",op[1]); click('[data-act=init]')
        elif k=="setf": sel_cd(op[1],op[2]); ch(f'[data-act=setf][data-i="{op[3]}"][data-k={op[4]}]',op[5])
        elif k=="fnote": sel_cd(op[1],op[2]); ch('[data-act=fnote]',op[3])
        elif k=="cf": sel_cd(op[1],op[2]); ch(f'[data-act=cf][data-k={op[3]}]',op[4])
        elif k=="well":
            import datetime as D
            ix=(D.date.fromisoformat(op[1])-D.date(2026,12,1)).days; sel_cd(ix//9,["J1","J2","J3","J4","J5","J6","J7","J8","J9"][ix%9]); ch(f'[data-act=well][data-k={op[2]}]',op[3])
        elif k=="done": sel_cd(op[1],op[2]); click(f'[data-act=done-{op[3]}]')
        elif k=="asplanned-f": sel_cd(op[1],op[2]); click('[data-act=asplanned-f]')
        elif k=="asplanned-c": sel_cd(op[1],op[2]); click('[data-act=asplanned-c]')
        elif k=="fcmax-add":
            route("test"); pg.evaluate("([v,d])=>{document.getElementById('fcmax-val').value=v;document.getElementById('fcmax-date').value=d}",[op[1],op[2]]); click('[data-act=fcmax-add]')
        elif k=="fcmax-del": route("test"); pg.evaluate("(i)=>{var b=document.querySelector('[data-act=fcmax-del][data-i=\"'+i+'\"]');b.click();b.click()}",op[1])
        elif k=="del-cardio": route("profil"); click(f'[data-act=del-cardio][data-i="{op[1]}"]')
        elif k=="del-max": route("suivi"); click(f'[data-act=del-max][data-i="{op[1]}"]')
        elif k=="mes-del": route("mesures"); pg.evaluate("(id)=>{var b=document.querySelector('[data-act=mes-open][data-id=\"'+id+'\"]');b.click();var d=document.querySelector('[data-act=mes-del]');d.click();d.click()}",op[1])
        elif k=="newmacro":
            route("plan"); pg.evaluate("(v)=>{document.getElementById('next-start').value=v;var b=document.querySelector('[data-act=newmacro]');b.click();b.click()}",op[1])
        elif k=="reset-plan": route("plan"); pg.evaluate("()=>{var b=document.querySelector('[data-act=reset-plan]');b.click();b.click()}")
        JS.append(pg.evaluate("localStorage.getItem('carnet9j-v1')"))
    # le champ « well » (sommeil) se saisit sur l'onglet Séance, jour sélectionné : traité à part ci-dessous
    print("erreurs:",errs[:3]); b.close()
json.dump({"today":TODAY,"now":now,"state":base,"ops":ops},open("/tmp/c9/act_cases.json","w"))
print("ops:",len(ops),"états JS:",len(JS))

subprocess.run("rm -rf outa && mkdir outa && javac -d outa /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Json.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Data.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Rules.java /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/Actions.java DumpAct.java 2>&1 | grep -v Picked",shell=True)
r=subprocess.run("java -cp outa app.carnet.c9j.DumpAct act_cases.json act_java.json 2>&1 | grep -v Picked",shell=True,capture_output=True,text=True); print(r.stdout[:1500])
J=json.load(open("act_java.json")); bad=0
for i,(a,b_) in enumerate(zip(JS,J)):
    if a!=b_:
        bad+=1
        if bad<=4:
            print("ECART op",i,ops[i]); 
            import difflib
            for j,(x,y) in enumerate(zip(a,b_)):
                if x!=y: print("  JS  :",a[max(0,j-80):j+120]); print("  JAVA:",b_[max(0,j-80):j+120]); break
print("opérations comparées:",len(JS),"écarts:",bad)
