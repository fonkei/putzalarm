"""Wandelt die gerenderten Sprites (hero_*, cape_*, germ_*, acc_*, giant_*) in verlustfreie WebP-Bilder um (kleinere App)."""
import pathlib
from PIL import Image

out = pathlib.Path(__file__).resolve().parent.parent / 'app/src/main/res/drawable-nodpi'
for p in sorted(out.glob('*.png')):
    if p.name.split('_')[0] in ('hero', 'cape', 'capemuster', 'germ', 'acc', 'giant', 'sleigh'):
        Image.open(p).save(p.with_suffix('.webp'), 'WEBP', lossless=True, method=6)
        p.unlink()
print('fertig')

# Marken-Figuren (Darth, Spinnen-Held, Fledermaus-Held, grüner Riese, Monster-Trainer) gibt es nur in der Familienversion
# (26.12.2026): ihre Bilder und ihre Lage gehören nach app/src/family, damit die Playstore-Version sie nicht enthält.
import json, re, shutil
# dazu Umhang und Ausrüstung der Netz-Pose, die nur der Spinnen-Held hat
MARKEN = re.compile(r'^hero_(darth|spinne|fledermaus|riese|trainer)_|_netz_')
root = out.parent.parent.parent  # app/src
fam = root / 'family/res/drawable-nodpi'
fam.mkdir(parents=True, exist_ok=True)
moved = 0
for p in sorted(out.iterdir()):
    if MARKEN.search(p.name):
        shutil.move(str(p), str(fam / p.name)); moved += 1
lay = out.parent / 'raw/hero_layout.json'
famlay = root / 'family/res/raw/hero_layout_marken.json'
L = json.loads(lay.read_text())
F = json.loads(famlay.read_text()) if famlay.exists() else {'at': {}}
for k in [k for k in L['at'] if MARKEN.search(k)]:
    F['at'][k] = L['at'].pop(k)
lay.write_text(json.dumps(L, separators=(',', ':')))
famlay.parent.mkdir(parents=True, exist_ok=True)
famlay.write_text(json.dumps(F, separators=(',', ':')))
if moved:
    print(moved, 'Marken-Bilder nach', fam)
