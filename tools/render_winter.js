// Rendert die Monster und Riesen-Bosse vom 30.12.2026 aus design/super-buersti-3d-modell.html, ohne vorhandene Bilder anzufassen:
//  - die drei neuen Formen (Herz, Wolke, Schneeflocke) in allen acht Farben: germ_<form>_c<farbe>_f0..f3
//    (f0/f1 Zappeln, f2/f3 Six-seven wie tools/render_germ_sixseven.js) und gestreift/getupft fürs Album
//  - die Riesen-Bosse 16 bis 23: giant_<nr>_f<0|1>
// Aufruf: node tools/render_winter.js <pfad/zu/three.min.js (three@0.149.0)>   danach: python3 tools/to_webp.py
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..');
const out = process.argv[3] ? path.resolve(process.argv[3]) : path.join(root, 'app/src/main/res/drawable-nodpi');
// Gleiche Reihenfolge wie die Palette in data/Data.kt
const PALETTE = [0xff5d8f, 0x7bdc5a, 0xffb627, 0x5ac8fa, 0xb57bff, 0xff7a5c, 0x3ee0b0, 0xffd23f];
// Neue Formen, gleiche Namen wie GermKind in ui/art/Germ.kt (klein geschrieben)
const KINDS = ['heart', 'cloud', 'flake'];
const PATTERNS = ['stripes', 'dots'];
const DOWN = 1.9, UP = 0.15;
// Riesen-Bosse 16 bis 23 wie in data/Data.kt (Giants): Form, Farbe, Extras
const GIANTS = [
  ['blob', 0xdfefff, { fur: true, horns: 2, hornColor: 0x9fe3ff, fangs: true }],
  ['spike', 0x4aa8e8, { icicles: true, teeth: true }],
  ['cloud', 0xbcd8ff, { snowball: true, earmuffs: true, fangs: true }],
  ['bean', 0x7bdc5a, { bobble: true, scarf: true, teeth: true }],
  ['heart', 0xff3d6f, { wings: true, wingColor: 0x8a1f4a, crown: true, fangs: true }],
  ['flake', 0x8fdcff, { frost: true, fangs: true }],
  ['cloud', 0x5a5f7a, { bolts: true, fangs: true }],
  ['jelly', 0x8a5530, { marshmallows: true, teeth: true }],
];
const GFROM = 16;

(async () => {
  fs.mkdirSync(out, { recursive: true });
  const browser = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 1000, height: 800 } });
  page.on('pageerror', e => console.error(e.message));
  await page.route('**/three.min.js', r => r.fulfill({ body: fs.readFileSync(process.argv[2]), contentType: 'application/javascript' }));
  await page.route('**fonts.googleapis.com**', r => r.abort());
  await page.goto('file://' + path.join(root, 'design/super-buersti-3d-modell.html') + '?render');
  await page.waitForFunction(() => window.PUTZ);

  const shots = await page.evaluate(({ PALETTE, KINDS, PATTERNS, DOWN, UP, GIANTS, GFROM }) => {
    const P = window.PUTZ, T = THREE, res = {};
    const { renderer, scene, hero } = P;
    renderer.setPixelRatio(1);
    renderer.setClearColor(0x000000, 0);
    P.glowDisc.visible = false;
    P.ground.visible = false;
    P.mons.forEach(m => { m.g.visible = false; });
    hero.visible = false;
    const grab = (cam, w, h) => { renderer.setSize(w, h, false); renderer.render(scene, cam); return renderer.domElement.toDataURL('image/png'); };
    const ortho = new T.OrthographicCamera(-0.6, 0.6, 0.6, -0.6, 0.1, 20);
    ortho.position.set(0, 0, 5); ortho.lookAt(0, 0, 0);
    KINDS.forEach(kind => PALETTE.forEach((hex, ci) => {
      const m = P.monster(kind, hex);
      m.g.position.set(0, 0, 0);
      [[0.3, -0.3], [-0.3, 0.3], [DOWN, UP], [-UP, -DOWN]].forEach(([l, r], f) => {
        m.arms[0].rotation.z = l; m.arms[1].rotation.z = r;
        res[`germ_${kind}_c${ci}_f${f}`] = grab(ortho, 256, 256);
      });
      scene.remove(m.g);
      PATTERNS.forEach(pt => {
        const mp = P.monster(kind, hex, pt);
        mp.g.position.set(0, 0, 0);
        mp.arms[0].rotation.z = 0.3; mp.arms[1].rotation.z = -0.3;
        res[`germ_${kind}_${pt}_c${ci}_f0`] = grab(ortho, 256, 256);
        scene.remove(mp.g);
      });
    }));
    const big = new T.OrthographicCamera(-0.82, 0.82, 0.86, -0.78, 0.1, 20);
    big.position.set(0, 0, 5); big.lookAt(0, 0, 0);
    GIANTS.forEach(([kind, hex, extra], i) => {
      const m = P.giant(kind, hex, extra);
      m.g.position.set(0, 0, 0); m.g.rotation.y = 0.18;
      [0.35, -0.35].forEach((w, f) => {
        m.arms[0].rotation.z = w; m.arms[1].rotation.z = -w;
        res[`giant_${GFROM + i}_f${f}`] = grab(big, 384, 384);
      });
      scene.remove(m.g);
    });
    return res;
  }, { PALETTE, KINDS, PATTERNS, DOWN, UP, GIANTS, GFROM });

  for (const [name, url] of Object.entries(shots)) fs.writeFileSync(path.join(out, name + '.png'), Buffer.from(url.split(',')[1], 'base64'));
  console.log(Object.keys(shots).length, 'Bilder in', out);
  await browser.close();
})();
