import json,subprocess,sys,re
subprocess.run("rm -rf /tmp/c9/s3/out && mkdir -p /tmp/c9/s3/out && javac -cp /tmp/h9t/apk/android34.jar -d /tmp/c9/s3/out /home/claude/carnet-android/app/src/main/java/app/carnet/c9j/{Json,Data,Rules,Actions,Series,Guided,Ramp}.java /tmp/c9/RunScen.java 2>&1 | grep -v Picked",shell=True,executable='/bin/bash')
r=subprocess.run("java -cp /tmp/c9/s3/out app.carnet.c9j.RunScen /tmp/c9/s3/scen_in.json /tmp/c9/s3/java_out.json 2>&1 | grep -v Picked",shell=True,capture_output=True,text=True); print(r.stdout[:2000])
S=json.load(open('/tmp/c9/s3/scen_in.json'))['scen']; A=json.load(open('/tmp/c9/s3/site_out.json')); Bj=json.load(open('/tmp/c9/s3/java_out.json'))
bad=0; n=0
def eq(a,b,path,diffs):
  global n
  if isinstance(a,dict) and isinstance(b,dict):
    for k in a:
      if k not in b: diffs.append(f'{path}.{k}: absent Java'); continue
      eq(a[k],b[k],path+'.'+k,diffs)
    for k in b:
      if k not in a: diffs.append(f'{path}.{k}: absent site')
  elif isinstance(a,list) and isinstance(b,list):
    if len(a)!=len(b): diffs.append(f'{path}: longueur {len(a)} / {len(b)}')
    for i,(x,y) in enumerate(zip(a,b)): eq(x,y,f'{path}[{i}]',diffs)
  else:
    n+=1
    if isinstance(a,(int,float)) and isinstance(b,(int,float)) and not isinstance(a,bool) and not isinstance(b,bool):
      if abs(a-b)>(2e-3 if path.endswith('.off') else 1e-6): diffs.append(f'{path}: site {a} Java {b}')
    elif a!=b: diffs.append(f'{path}: site {a!r} Java {b!r}')
for sc,a,b in zip(S,A,Bj):
  d=[]
  if a is None: print('SITE EN ECHEC',sc['name']); bad+=1; continue
  a=dict(a); a.pop('info',None); a['spoken']=[x for x in a['spoken'] if x[0]>=0]
  # prev/next absents du DOM pour la séance facile
  for sa,sb in zip(a['snaps'] if sc['mode']=='guided' else [],b['snaps']):
    if sa.get('prev') is None: sb['prev']=None; sb['next']=None
    if sa.get('hr') is None: sb['hr']=None
  mask=lambda s: re.sub(r'"id":"[0-9a-z]+"','"id":"#"',s)
  a['state']=mask(a['state']); b['state']=mask(b['state'])
  eq(a,b,sc['name'],d)
  # les annonces: texte et temps
  print(('OK  ' if not d else 'ECART ')+sc['name'],'| annonces',len(a['spoken']),'| instantanés',len(a['snaps']),'| résultat',bool(a['result']))
  for x in d[:12]: print('    ',x)
  bad+=len(d)
print('valeurs comparées',n,'écarts',bad)
