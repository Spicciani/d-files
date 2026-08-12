/**
 * Genera `public/og-default.png` (1200×630) e le icone raster.
 *
 * Perché passa da un browser invece che da sharp come le copertine: questa
 * immagine contiene testo, e va composta con i font veri del progetto.
 * librsvg dentro sharp userebbe i font di sistema, che nel container non ci
 * sono. Chromium invece carica i .woff2 da `src/styles/fonts/`, quindi il
 * risultato è tipograficamente identico al sito.
 *
 * Uso: node scripts/genera-og.mjs
 */
import { chromium } from 'playwright';
import sharp from 'sharp';
import { writeFileSync, mkdirSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, resolve } from 'node:path';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const fonts = `file://${root}/src/styles/fonts`;
const tmp = `${root}/.og-build.html`;

const html = `<!doctype html>
<html lang="it"><head><meta charset="utf-8"><style>
  @font-face { font-family: 'Newsreader'; font-style: normal; font-weight: 200 800;
    src: url('${fonts}/newsreader-latin-wght-normal.woff2') format('woff2-variations'); }
  @font-face { font-family: 'Newsreader'; font-style: italic; font-weight: 200 800;
    src: url('${fonts}/newsreader-latin-wght-italic.woff2') format('woff2-variations'); }
  @font-face { font-family: 'IBM Plex Mono'; font-weight: 400;
    src: url('${fonts}/ibm-plex-mono-latin-400-normal.woff2') format('woff2'); }
  @font-face { font-family: 'IBM Plex Mono'; font-weight: 600;
    src: url('${fonts}/ibm-plex-mono-latin-600-normal.woff2') format('woff2'); }

  * { margin: 0; box-sizing: border-box; }
  body { width: 1200px; height: 630px; background: #0A0D0E; color: #EEF4F3;
         font-family: 'Newsreader', serif; position: relative; overflow: hidden; }
  .grid { position: absolute; inset: 0;
    background-image: linear-gradient(to right, rgba(121,231,216,0.055) 1px, transparent 1px),
                      linear-gradient(to bottom, rgba(121,231,216,0.055) 1px, transparent 1px);
    background-size: 96px 96px;
    -webkit-mask-image: radial-gradient(120% 90% at 50% 0%, #000 18%, transparent 80%); }
  .pad { position: relative; padding: 64px 72px; height: 100%;
         display: flex; flex-direction: column; justify-content: space-between; }
  .top { display: flex; align-items: baseline; gap: 20px; }
  .mark { font-family: 'IBM Plex Mono', monospace; font-size: 26px; font-weight: 600;
          letter-spacing: 0.16em; color: #E6EDEC; }
  .kick { font-family: 'IBM Plex Mono', monospace; font-size: 13px; letter-spacing: 0.24em;
          text-transform: uppercase; color: #5E6B6D; }
  h1 { font-size: 76px; line-height: 1.0; letter-spacing: -0.02em; font-weight: 400; max-width: 17ch; }
  .em { font-style: italic; font-weight: 300; color: #9EAAAA; }
  .ac { color: #79E7D8; }
  .foot { display: flex; align-items: center; justify-content: space-between;
          border-top: 1px solid #1A2124; padding-top: 22px;
          font-family: 'IBM Plex Mono', monospace; font-size: 13px; letter-spacing: 0.18em;
          text-transform: uppercase; color: #6D7A7B; }
  .dot { display: inline-block; width: 8px; height: 8px; background: #79E7D8; margin-right: 12px; }
</style></head>
<body>
  <div class="grid"></div>
  <div class="pad">
    <div class="top"><span class="mark">D&#8209;FILES</span><span class="kick">Archivio d'indagine</span></div>
    <h1>Ogni fenomeno<br><span class="em">ha</span> <span class="ac">un meccanismo</span>.</h1>
    <div class="foot"><span><span class="dot"></span>Fenomeni anomali, ridotti a dati</span><span>d-files</span></div>
  </div>
</body></html>`;

writeFileSync(tmp, html);

const browser = await chromium.launch({ executablePath: '/opt/pw-browsers/chromium' });
const page = await browser.newPage({ viewport: { width: 1200, height: 630 } });
await page.goto(`file://${tmp}`, { waitUntil: 'networkidle' });
await page.evaluate(() => document.fonts.ready);

mkdirSync(`${root}/public`, { recursive: true });
await page.screenshot({ path: `${root}/public/og-default.png` });
await browser.close();
console.log('✓ public/og-default.png');

/* Icone raster derivate dal favicon SVG, così restano una cosa sola. */
const svg = `${root}/public/favicon.svg`;
await sharp(svg, { density: 384 }).resize(180, 180).png().toFile(`${root}/public/apple-touch-icon.png`);
console.log('✓ public/apple-touch-icon.png');
await sharp(svg, { density: 384 }).resize(32, 32).png().toFile(`${root}/public/favicon-32.png`);
console.log('✓ public/favicon-32.png');
