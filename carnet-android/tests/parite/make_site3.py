# Fabrique une copie du site qui expose ses fonctions internes (window.__t) pour le test de parité des moteurs de séance.
s=open('/home/claude/poc/carnet.html').read().split('\n')
i=[k for k,l in enumerate(s) if l.strip()=='})();'][-1]
s.insert(i,"window.__t={get am(){return am},amStats:amStats,amCheck:amCheck,amWeek:amWeek,get gs(){return gs},get rt(){return rt},get sel(){return sel},gsTick:gsTick,gsJump:gsJump,rtTick:rtTick,cardioFor:cardioFor,DAYS:DAYS,gsStats:gsStats,gsSer:gsSer};")
import os; os.makedirs('/tmp/c9/s3/site',exist_ok=True); open('/tmp/c9/s3/site/carnet.html','w').write('\n'.join(s))
