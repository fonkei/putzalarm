// Rendert den Weihnachtsschlitten aus design/weihnachtsschlitten.html als Bilder für die App: sleigh_f0 … sleigh_f3
// (gleicher Ausschnitt für alle Bilder, durchsichtiger Hintergrund). Die App lässt ihn vom 20. bis 24. Dezember beim Putzen vorbeifliegen.
// Aufruf: node tools/render_sleigh.js <pfad/zu/three.min.js (three@0.149.0)>   danach: python3 tools/to_webp.py
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..');
const out = path.join(root, 'app/src/main/res/drawable-nodpi');
const FRAMES = 4;

(async () => {
  const browser = await chromium.launch({ args: ['--use-gl=swiftshader', '--enable-webgl', '--ignore-gpu-blocklist', '--enable-unsafe-swiftshader'] });
  const page = await browser.newPage({ viewport: { width: 1400, height: 700 } });
  page.on('pageerror', e => console.error(e.message));
  await page.route('**/three.min.js', r => r.fulfill({ body: fs.readFileSync(process.argv[2]), contentType: 'application/javascript' }));
  await page.route('**fonts.g*', r => r.abort());
  await page.goto('file://' + path.join(root, 'design/weihnachtsschlitten.html') + '?render');
  await page.waitForFunction(() => window.SL);
  const shots = await page.evaluate((FRAMES) => {
    const { renderer, scene, camera, sleighAll, snow, sparks, animate } = window.SL;
    const W = 1400, H = 700;
    renderer.setPixelRatio(1); renderer.setSize(W, H, false); renderer.setClearColor(0, 0);
    renderer.shadowMap.enabled = false; scene.background = null; snow.visible = false; sparks.visible = false;
    camera.aspect = W / H; camera.position.set(0, 2.6, 6.8); camera.lookAt(0, 1.0, 0); camera.updateProjectionMatrix();
    sleighAll.rotation.set(0, -0.42, 0.05); sleighAll.position.set(-1.45, 0.1, -0.6); sleighAll.scale.setScalar(1);
    const period = 2 * Math.PI / 6; // ein Wipp-Zyklus der Zugmonster
    const imgs = [];
    for (let i = 0; i < FRAMES; i++) {
      animate(i * period / FRAMES);
      renderer.render(scene, camera);
      const c = document.createElement('canvas'); c.width = W; c.height = H; c.getContext('2d').drawImage(renderer.domElement, 0, 0);
      imgs.push(c);
    }
    // gemeinsamer Ausschnitt aller Bilder
    let x0 = W, y0 = H, x1 = -1, y1 = -1;
    for (const c of imgs) {
      const d = c.getContext('2d').getImageData(0, 0, W, H).data;
      for (let y = 0; y < H; y++) for (let x = 0; x < W; x++) if (d[(y * W + x) * 4 + 3] > 2) {
        if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y;
      }
    }
    x0 = Math.max(0, x0 - 2); y0 = Math.max(0, y0 - 2); x1 = Math.min(W - 1, x1 + 2); y1 = Math.min(H - 1, y1 + 2);
    return imgs.map(c => { const o = document.createElement('canvas'); o.width = x1 - x0 + 1; o.height = y1 - y0 + 1;
      o.getContext('2d').drawImage(c, x0, y0, o.width, o.height, 0, 0, o.width, o.height); return o.toDataURL('image/png'); });
  }, FRAMES);
  shots.forEach((url, i) => fs.writeFileSync(path.join(out, `sleigh_f${i}.png`), Buffer.from(url.split(',')[1], 'base64')));
  console.log(shots.length, 'Bilder in', out);
  await browser.close();
})();
