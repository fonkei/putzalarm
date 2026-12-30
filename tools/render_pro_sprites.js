// Rendert die Ersatzbilder von Super Bürsti (hero_*, cape_*, acc_*) aus dem neuen 3D-Modell design/super-buersti-pro.html.
// Die App zeigt sie, solange die 3D-Szene lädt, in ruhigen Vorschauen (Schrank-Kacheln) und auf Geräten ohne 3D.
// Aufruf: node tools/render_pro_sprites.js <pfad/zu/three.min.js (three@0.149.0)>   danach: python3 tools/to_webp.py
// Monster (germ_*) und Riesen (giant_*) bleiben unverändert.
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..');
const out = path.join(root, 'app/src/main/res/drawable-nodpi');
// Gleiche Bilder je Bewegung wie HeroPose in ui/art/Sprites.kt
const POSES = { flex: 2, wave: 4, jubel: 4, dance: 4, brush: 4, box: 4, moonwalk: 4, karate: 4, jack: 4, spin: 4, robot: 4, guitar: 4, fly: 4, floss: 4, dab: 4, chicken: 4, hula: 4, stomp: 4, run: 4, sixseven: 4, fallrueck: 8, netz: 4, heul: 4, horn: 4 };
const ALL_COSTUMES = ['gold', 'chrom', 'neon', 'darth', 'feuer', 'eis', 'fussball', 'ballerina', 'spinne', 'weihnacht', 'einhorn', 'fledermaus', 'riese', 'trainer',
  'astronaut', 'ninja', 'dino', 'roboter', 'ritter', 'hai', 'magier', 'feuerwehr', 'pharao', 'eiscreme', 'blitz', 'pilot',
  // 26.12.2026: eigene Figuren (die Marken-Figuren oben schiebt tools/to_webp.py danach nach app/src/family)
  'white', 'nashorn', 'werwolf', 'brocki', 'zahnula',
  // 30.12.2026: sieben neue Kostüme
  'schneemann', 'pinguin', 'drache', 'biene', 'polizei', 'loewe', 'rennfahrer'];
// Nur einzelne Kostüme neu rendern (der Rest bleibt, wie er ist): NUR=fussball,ballerina node tools/render_pro_sprites.js ...
const ONLY = process.env.NUR ? process.env.NUR.split(',') : null;
const COSTUMES = ONLY || ALL_COSTUMES;
// Nur neue Bewegungen rendern (alle Kostüme, Umhang, Ausrüstung; der Rest bleibt): POSEN=sixseven node tools/render_pro_sprites.js ...
const POSEN = process.env.POSEN ? process.env.POSEN.split(',') : null;
if (POSEN) for (const k of Object.keys(POSES)) if (!POSEN.includes(k)) delete POSES[k];
// Nur neue Ausrüstung rendern (alle Bewegungen, nur die Ebene acc_<teil>_*; der Rest bleibt): TEILE=sombrero,diadem node ...
const TEILE = process.env.TEILE ? process.env.TEILE.split(',') : null;

(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 450, height: 780 } });
  page.on('pageerror', e => console.error(e.message));
  await page.route('**/three.min.js', r => r.fulfill({ body: fs.readFileSync(process.argv[2]), contentType: 'application/javascript' }));
  await page.route('**fonts.googleapis.com**', r => r.abort());
  await page.route('**fonts.gstatic.com**', r => r.abort());
  await page.goto('file://' + path.join(root, 'design/super-buersti-pro.html') + '?test');
  await page.waitForFunction(() => window.PUTZ && window.PUTZ.R);

  const shots = await page.evaluate(({ POSES, COSTUMES, ONLY, TEILE, WITH_CAPE }) => {
    const P = window.PUTZ, R = P.R, T = THREE, res = {};
    const { renderer, scene } = P;
    const W = 450, H = 600, MW = 84, MH = 64;
    // Über dem Bild 180 Punkte Luft, damit hohe Hüte, Helme und Hörner beim Fliegen und Springen nicht oben abgeschnitten werden.
    // Lage (at) bleibt im Raster 450 × 600 und darf dann oben negativ sein.
    const TOP = 180, CH = H + TOP;
    renderer.setPixelRatio(1);
    renderer.setSize(W, CH, false);
    renderer.setClearColor(0x000000, 0);
    renderer.shadowMap.enabled = false;
    scene.background = null;
    R.ground.visible = false; R.glowDisc.visible = false; R.blob.visible = false; // den Bodenschatten zeichnet die App selbst
    // gleiche Kamera wie die 3D-Szene in der App
    const cam = new T.PerspectiveCamera(32, W / H, 0.1, 100);
    cam.position.set(0, 1.95, 8.9); cam.lookAt(0, 1.95, 0);
    cam.setViewOffset(W, H, 0, -TOP, W, CH);
    R.noBlink();
    R.setFace('freundlich');
    // Moonwalk auf der Stelle, sonst läuft er aus dem Bild
    delete R.CLIPS.moonwalk.circle;

    const depthOnly = new T.MeshBasicMaterial({ colorWrite: false });
    const capeWhite = R.capeMesh.material.clone(); capeWhite.color.setHex(0xffffff);
    if (capeWhite.sheenColor) capeWhite.sheenColor.setHex(0xffffff);
    const accMeshes = new Set();
    Object.values(R.ACC).forEach(g => g.traverse(m => { if (m.isMesh) accMeshes.add(m); }));
    // Ebene rendern: 'body' (ohne Umhang und Ausrüstung), 'cape' (weiß) oder ein Ausrüstungsteil.
    // Alles andere schreibt nur in den Tiefenpuffer, damit sich die Ebenen richtig verdecken.
    const layer = (which, acc) => {
      const swap = [];
      scene.traverse(m => {
        if (!m.isMesh || !m.visible) return;
        if (m === R.ground || m === R.glowDisc || m === R.blob) return;
        let show;
        if (which === 'body') show = m !== R.capeMesh && !accMeshes.has(m);
        else if (which === 'cape') show = m === R.capeMesh;
        else show = acc.has(m);
        swap.push([m, m.material, m.renderOrder]);
        if (!show) { m.material = depthOnly; m.renderOrder = -1; }
        else if (m === R.capeMesh) m.material = capeWhite;
      });
      renderer.render(scene, cam);
      swap.forEach(([m, mat, ro]) => { m.material = mat; m.renderOrder = ro; });
    };
    const cv = document.createElement('canvas'); cv.width = W; cv.height = CH;
    const g2 = cv.getContext('2d', { willReadFrequently: true });
    const crop = (x, y, w, h) => {
      const c = document.createElement('canvas'); c.width = w; c.height = h;
      c.getContext('2d').drawImage(renderer.domElement, x, y, w, h, 0, 0, w, h);
      return c.toDataURL('image/png');
    };
    const trimmed = () => {
      g2.clearRect(0, 0, W, CH); g2.drawImage(renderer.domElement, 0, 0);
      const d = g2.getImageData(0, 0, W, CH).data;
      let x0 = W, y0 = CH, x1 = -1, y1 = -1;
      for (let y = 0; y < CH; y++) for (let x = 0; x < W; x++) if (d[(y * W + x) * 4 + 3] > 2) {
        if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y;
      }
      if (x1 < 0) return null;
      x0 = Math.max(0, x0 - 1); y0 = Math.max(0, y0 - 1); x1 = Math.min(W - 1, x1 + 1); y1 = Math.min(CH - 1, y1 + 1);
      return { url: crop(x0, y0, x1 - x0 + 1, y1 - y0 + 1), at: [x0, y0 - TOP] };
    };
    const at = {}, mouths = {};
    const MOUTH = { rest: [0.08, 1, 1, 0], grin: [0.32, 1.12, 1, 1], laugh: [0.78, 1.18, 1, 1] };
    // Wolfsgeheul: runder, offener Mund ohne Lächeln, auch in den Sprech-Ausschnitten
    const HOWL = { rest: [0.62, 0.62, 0, 0], grin: [0.5, 0.58, 0, 0], laugh: [0.78, 0.66, 0, 0] };
    const run = (dt, n) => { for (let i = 0; i < n; i++) P.step(dt); };

    for (const [pose, nf] of Object.entries(POSES)) {
      const clip = R.CLIPS[pose];
      const MO = clip.howl ? HOWL : MOUTH;
      P.costume('gold');
      P.setClip(pose);
      run(1 / 60, 150); // einschwingen (Federn, Umhang)
      const stepT = clip.T / nf;
      for (let i = 0; i < nf; i++) {
        if (i > 0) run(1 / 120, Math.max(1, Math.round(stepT * 120)));
        R.noBlink();
        const name = `${pose}_${i}`;
        // Mund-Ausschnitt: Stelle des Mundes im Bild
        const mp = R.mouthG.getWorldPosition(new T.Vector3()).project(cam);
        const cx = Math.round((mp.x + 1) / 2 * W), cy = Math.round((1 - mp.y) / 2 * CH) - TOP;
        mouths[name] = [cx - MW / 2, cy - MH / 2];
        for (const c of (TEILE ? [] : COSTUMES)) {
          // pharaohut: Pharao ohne Kopftuch, für Hüte (in 3D weicht das Kopftuch ebenfalls jedem Hut)
          const bare = c === 'pharaohut';
          P.costume(bare ? 'pharao' : c);
          if (bare) { P.setHat('pirat'); R.ACC.pirat.visible = false; }
          R.mini.visible = !!clip.brush && c !== 'darth';
          R.setMouth(...MO.rest); layer('body');
          const t = trimmed(); res[`hero_${c}_${name}`] = t.url; at[`hero_${c}_${name}`] = t.at;
          if (bare) { P.setHat(null); continue; } // Mund-Ausschnitte wie beim normalen Pharao
          R.setMouth(...MO.grin); layer('body'); res[`hero_${c}_${name}_grin`] = crop(cx - MW / 2, cy + TOP - MH / 2, MW, MH);
          R.setMouth(...MO.laugh); layer('body'); res[`hero_${c}_${name}_laugh`] = crop(cx - MW / 2, cy + TOP - MH / 2, MW, MH);
          R.setMouth(...MO.rest);
        }
        if (ONLY && !WITH_CAPE) continue; // Umhang und Ausrüstung sind für alle Kostüme gleich
        P.costume('gold');
        R.mini.visible = !!clip.brush;
        let t;
        if (!TEILE) { layer('cape'); t = trimmed(); if (t) { res[`cape_${name}`] = t.url; at[`cape_${name}`] = t.at; } }
        for (const [k, grp] of Object.entries(R.ACC)) {
          if (TEILE && !TEILE.includes(k)) continue;
          const ms = new Set(); grp.traverse(m => { if (m.isMesh) ms.add(m); });
          const was = grp.visible; grp.visible = true;
          layer('acc', ms);
          grp.visible = was;
          t = trimmed(); if (t) { res[`acc_${k}_${name}`] = t.url; at[`acc_${k}_${name}`] = t.at; }
        }
      }
    }
    res.__layout = JSON.stringify({ w: W, h: H, mw: MW, mh: MH, mouth: mouths, at });
    return res;
  }, { POSES, COSTUMES, ONLY, TEILE, WITH_CAPE: !!POSEN });

  const layoutFile = path.join(root, 'app/src/main/res/raw/hero_layout.json');
  let layout = JSON.parse(shots.__layout);
  delete shots.__layout;
  if (TEILE) {
    // nur die Lage der neuen Teile in die bestehende Lage-Datei einfügen
    const old = JSON.parse(fs.readFileSync(layoutFile, 'utf8'));
    Object.assign(old.at, layout.at);
    layout = old;
  } else if (POSEN) {
    // in die bestehende Lage-Datei einfügen, nur die Bilder dieser Bewegungen ersetzen
    const old = JSON.parse(fs.readFileSync(layoutFile, 'utf8'));
    Object.assign(old.at, layout.at);
    Object.assign(old.mouth, layout.mouth);
    layout = old;
    const mine = new RegExp('_(' + POSEN.join('|') + ')_\\d+(_grin|_laugh)?\\.(png|webp)$');
    for (const f of fs.readdirSync(out)) if (/^(hero|cape|acc)_/.test(f) && mine.test(f)) fs.unlinkSync(path.join(out, f));
  } else if (ONLY) {
    // in die bestehende Lage-Datei einfügen und nur die Bilder dieser Kostüme ersetzen
    const old = JSON.parse(fs.readFileSync(layoutFile, 'utf8'));
    Object.assign(old.at, layout.at);
    layout = old;
    const mine = new RegExp('^hero_(' + ONLY.join('|') + ')_');
    for (const f of fs.readdirSync(out)) if (mine.test(f)) fs.unlinkSync(path.join(out, f));
  } else for (const f of fs.readdirSync(out)) if (/^(hero|cape|acc)_/.test(f)) fs.unlinkSync(path.join(out, f));
  fs.writeFileSync(layoutFile, JSON.stringify(layout));
  for (const [name, url] of Object.entries(shots)) fs.writeFileSync(path.join(out, name + '.png'), Buffer.from(url.split(',')[1], 'base64'));
  console.log(Object.keys(shots).length, 'Bilder in', out);
  await browser.close();
})();
