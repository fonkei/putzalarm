// Malt die gemusterten Umhänge (design/pro/capes.js, dieselben Muster wie in der 3D-Szene) als kleine Bilder für den
// Schrank und die Gewinne: app/src/main/res/drawable-nodpi/capemuster_<name>.png
// Aufruf: node tools/render_cape_swatches.js   danach: python3 tools/to_webp.py
const { chromium } = require('playwright');
const fs = require('fs');
const path = require('path');

const root = path.resolve(__dirname, '..');
const out = path.join(root, 'app/src/main/res/drawable-nodpi');
(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage();
  await page.setContent('<body></body>');
  await page.addScriptTag({ content: fs.readFileSync(path.join(root, 'design/pro/capes.js'), 'utf8') });
  const shots = await page.evaluate(() => {
    const res = {};
    // gleiches Seitenverhältnis wie die Textur (256 x 512), nur kleiner gerechnet
    for (const k of CAPE_MUSTER.keys) {
      const c = document.createElement('canvas'); c.width = 160; c.height = 320;
      c.getContext('2d').drawImage(CAPE_MUSTER.canvas(k), 0, 0, 160, 320);
      res[k] = c.toDataURL('image/png');
    }
    return res;
  });
  for (const [k, url] of Object.entries(shots)) fs.writeFileSync(path.join(out, `capemuster_${k}.png`), Buffer.from(url.split(',')[1], 'base64'));
  console.log(Object.keys(shots).length + ' Umhang-Muster');
  await browser.close();
})();
