# Baut design/super-buersti-pro.html aus template.html und Helm/Ausrüstung der alten Vorschau
import os
d=os.path.dirname(os.path.abspath(__file__));root=os.path.dirname(d)
src=open(os.path.join(root,'super-buersti-3d-modell.html'),encoding='utf8').read().split('\n')
# Bereiche über ihre Überschriften suchen statt über feste Zeilennummern (die verrutschen, wenn oben etwas dazukommt)
def at(prefix,start=0):return next(i for i in range(start,len(src)) if src[i].startswith(prefix))
h0=at('// --- Darth Bürsti:');h1=at('  saber.rotation.x=1.05;}',h0)
a0=at('// --- Ausrüstung');a1=at('// --- Kostüme ---',a0)
helmet='\n'.join(src[h0:h1+1]);acc='\n'.join(src[a0:a1])
t=open(os.path.join(d,'template.html'),encoding='utf8').read()
t=t.replace("B[bn].add(ring);neon.add(ring.clone());ring.userData.neon=true;","B[bn].add(ring);ring.userData.neon=true;").replace("const neon=new THREE.Group();\n","")
capes=open(os.path.join(d,'capes.js'),encoding='utf8').read()
t=t.replace('/*@@HELMET@@*/',helmet).replace('/*@@ACC@@*/',acc).replace('/*@@CAPES@@*/',capes)
open(os.path.join(root,'super-buersti-pro.html'),'w',encoding='utf8').write(t)

# App-Version: gleiche Szene ohne Knöpfe, three.js liegt daneben (kein Netz nötig)
s=t.index('<script>\n(function(){');e=t.rindex('</script>')
core=t[s+len('<script>'):e]
app='''<!doctype html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>html,body{margin:0;height:100%;background:transparent;overflow:hidden}#stage{position:fixed!important;left:0;top:0;width:100vw!important;height:100vh!important}canvas{display:block;width:100%!important;height:100%!important}#loading{display:none}</style>
</head><body><div id="stage"><div id="loading"></div></div>
<script>window.PUTZ_APP=true;window.onerror=function(m,u,l,c){try{Android.log("JS-Fehler: "+m+" @"+l+":"+c);}catch(e){}};</script>
<script src="three.min.js"></script>
<script>'''+core+'''</script>
</body></html>
'''
# Zwei Versionen (26.12.2026, Konnis Wunsch): die Familienversion (Standard, mit allen Kostümen) und die Playstore-Version
# ohne Marken-Figuren (Darth, Spinnen-Held, Fledermaus-Held, grüner Riese, Monster-Trainer mit Funki). Deren Teile stehen in
# template.html zwischen //MARKE{ und //}MARKE oder in Zeilen mit /*MARKE*/ bzw. <!--MARKE-->; die Playstore-Version lässt sie weg.
import re
def store(x):
    x=re.sub(r'//MARKE\{\n.*?//\}MARKE\n','',x,flags=re.S)
    x='\n'.join(l for l in x.split('\n') if '/*MARKE*/' not in l and '<!--MARKE-->' not in l)
    for k in ['darth','spinne','fledermaus','riese','trainer']: x=x.replace("'%s',"%k,'',1) if "group('c-'" in x else x
    x=re.sub(r"group\('c-',\[([^\]]*)\]",lambda m:"group('c-',["+re.sub(r"'(darth|spinne|fledermaus|riese|trainer)',","",m.group(1))+"]",x)
    # Lichtschwert gar nicht erst bauen (White Bürsti hat seine eigene Chrom-Zahnbürste)
    i=x.index('const saber=new THREE.Group();');j=x.index('saber.rotation.x=1.05;}',i)+len('saber.rotation.x=1.05;}')
    x=x[:i]+'const saber=new THREE.Group();'+x[j:]
    # Kommentarzeilen raus (sie erzählen die Geschichte der Marken-Figuren) und den Helm-Schalter neutral benennen
    x='\n'.join(l for l in x.split('\n') if not l.lstrip().startswith('//'))
    x=re.sub(r'\bdarth','helm',x).replace('// Eigener Ritterhelm für Darth Bürsti:','// Ritterhelm:')
    for w in ['Darth','darth','Lichtschwert','Spinnen','Fledermaus','Funki','Riese','Trainer','spinne','fledermaus','riese','trainer','Hulk','Pok']:
        assert w not in x, w
    return x
app_root=os.path.join(os.path.dirname(root),'app','src')
for ed,html in [('family',app),('store',store(app))]:
    out=os.path.join(app_root,ed,'assets','buersti','index.html')
    os.makedirs(os.path.dirname(out),exist_ok=True)
    open(out,'w',encoding='utf8').write(html)
