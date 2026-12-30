// Rendert die "Six seven"-Bilder der fliegenden Monster aus design/super-buersti-3d-modell.html:
// germ_<form>_c<farbe>_f2 (linkes Ärmchen oben, rechtes unten) und _f3 (umgekehrt), nur einfarbige Monster.
// Die übrigen Bilder bleiben unberührt.
// Aufruf: node tools/render_germ_sixseven.js <pfad/zu/three.min.js (three@0.149.0)> [Ausgabeordner]
// Danach: python3 tools/to_webp.py
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..');
const out = process.argv[3] ? path.resolve(process.argv[3]) : path.join(root, 'app/src/main/res/drawable-nodpi');
// Gleiche Reihenfolge wie in tools/render_sprites.js
const PALETTE = [0xff5d8f, 0x7bdc5a, 0xffb627, 0x5ac8fa, 0xb57bff, 0xff7a5c, 0x3ee0b0, 0xffd23f];
const KINDS = ['blob', 'spike', 'bean', 'cyclops', 'cube', 'star', 'drop', 'jelly', 'heart', 'cloud', 'flake'];
// Ärmchen-Drehung um die Schulter (Bogenmaß): das untere hängt außen nach unten (weiter raus würde es am Bildrand abgeschnitten), das obere ein Stück höher
const DOWN = +(process.env.DOWN || 1.9), UP = +(process.env.UP || 0.15);

(async () => {
  fs.mkdirSync(out, { recursive: true });
  const browser = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 1000, height: 800 } });
  page.on('pageerror', e => console.error(e.message));
  await page.route('**/three.min.js', r => r.fulfill({ body: fs.readFileSync(process.argv[2]), contentType: 'application/javascript' }));
  await page.route('**fonts.googleapis.com**', r => r.abort());
  await page.goto('file://' + path.join(root, 'design/super-buersti-3d-modell.html') + '?render');
  await page.waitForFunction(() => window.PUTZ);

  const shots = await page.evaluate(({ PALETTE, KINDS, DOWN, UP }) => {
    const P = window.PUTZ, T = THREE, res = {};
    const { renderer, scene, hero } = P;
    renderer.setPixelRatio(1);
    renderer.setClearColor(0x000000, 0);
    P.glowDisc.visible = false;
    P.ground.visible = false;
    P.mons.forEach(m => { m.g.visible = false; });
    hero.visible = false;
    const ortho = new T.OrthographicCamera(-0.6, 0.6, 0.6, -0.6, 0.1, 20);
    ortho.position.set(0, 0, 5); ortho.lookAt(0, 0, 0);
    const grab = () => { renderer.setSize(256, 256, false); renderer.render(scene, ortho); return renderer.domElement.toDataURL('image/png'); };
    KINDS.forEach(kind => PALETTE.forEach((hex, ci) => {
      const m = P.monster(kind, hex);
      m.g.position.set(0, 0, 0);
      // Wie eine Waage: eins oben, das andere unten (arms[0] = links, positiv dreht es nach außen runter)
      [[DOWN, UP], [-UP, -DOWN]].forEach(([l, r], k) => {
        m.arms[0].rotation.z = l; m.arms[1].rotation.z = r;
        res[`germ_${kind}_c${ci}_f${2 + k}`] = grab();
      });
      scene.remove(m.g);
    }));
    return res;
  }, { PALETTE, KINDS, DOWN, UP });

  for (const [name, url] of Object.entries(shots)) fs.writeFileSync(path.join(out, name + '.png'), Buffer.from(url.split(',')[1], 'base64'));
  console.log(Object.keys(shots).length, 'Bilder in', out);
  await browser.close();
})();
