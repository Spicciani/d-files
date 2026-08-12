import sharp from 'sharp';
import { mkdirSync } from 'node:fs';

const W = 1600;
const H = 900;
const OUT = '/home/user/d-files/src/assets/casi';
mkdirSync(OUT, { recursive: true });

// Palette del design system.
const VOID = '#0A0D0E';
const ACCENT = '#79E7D8';
const PAPER = '#E5DCC6';
const SEPIA = '#8B7F66';
const INK = '#24211C';

/** Griglia millimetrata + vignettatura, comuni a tutte le copertine. */
const chrome = `
  <defs>
    <pattern id="grid" width="96" height="96" patternUnits="userSpaceOnUse">
      <path d="M96 0H0V96" fill="none" stroke="${ACCENT}" stroke-opacity="0.05" stroke-width="1"/>
    </pattern>
    <radialGradient id="vig" cx="50%" cy="42%" r="78%">
      <stop offset="55%" stop-color="#000" stop-opacity="0"/>
      <stop offset="100%" stop-color="#000" stop-opacity="0.75"/>
    </radialGradient>
  </defs>`;

const grid = `<rect width="${W}" height="${H}" fill="url(#grid)"/>`;
const vignette = `<rect width="${W}" height="${H}" fill="url(#vig)"/>`;

/* --- 1. Val Vestino: creste notturne e la condotta sepolta ------------------ */
const campana = `
<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}">
  ${chrome}
  <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
    <stop offset="0%" stop-color="#0E1518"/>
    <stop offset="60%" stop-color="#0B1012"/>
    <stop offset="100%" stop-color="${VOID}"/>
  </linearGradient>
  <rect width="${W}" height="${H}" fill="url(#sky)"/>
  ${grid}

  <!-- creste, dalla più lontana alla più vicina -->
  <path d="M0 470 L250 360 L420 430 L640 300 L900 425 L1150 340 L1380 440 L1600 380 L1600 900 L0 900Z" fill="#0D1416" opacity="0.9"/>
  <path d="M0 560 L300 470 L520 540 L780 420 L1020 530 L1290 455 L1600 545 L1600 900 L0 900Z" fill="#0B1113"/>
  <path d="M0 680 L340 600 L610 665 L880 575 L1180 660 L1450 600 L1600 650 L1600 900 L0 900Z" fill="#090D0F"/>

  <!-- la condotta: linea sepolta e il giunto che scatta -->
  <line x1="-20" y1="806" x2="1620" y2="782" stroke="${ACCENT}" stroke-opacity="0.28" stroke-width="3"/>
  <line x1="-20" y1="814" x2="1620" y2="790" stroke="${ACCENT}" stroke-opacity="0.10" stroke-width="10"/>
  <circle cx="905" cy="795" r="46" fill="${ACCENT}" opacity="0.07"/>
  <circle cx="905" cy="795" r="19" fill="${ACCENT}" opacity="0.16"/>
  <circle cx="905" cy="795" r="6" fill="${ACCENT}"/>

  ${vignette}
</svg>`;

/* --- 2. Corridoio 4: prospettiva e luce radente ----------------------------- */
const corridoio = `
<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}">
  ${chrome}
  <linearGradient id="shaft" x1="0" y1="0" x2="1" y2="0.4">
    <stop offset="0%" stop-color="#C7D2D0" stop-opacity="0.16"/>
    <stop offset="100%" stop-color="#C7D2D0" stop-opacity="0"/>
  </linearGradient>
  <rect width="${W}" height="${H}" fill="${VOID}"/>
  ${grid}

  <!-- pareti e soffitto convergenti verso il fondo del corridoio -->
  <path d="M0 0 L560 300 L560 620 L0 900Z" fill="#0C1214"/>
  <path d="M${W} 0 L1040 300 L1040 620 L${W} 900Z" fill="#0A1012"/>
  <path d="M0 0 L560 300 L1040 300 L${W} 0Z" fill="#0B1113"/>
  <path d="M0 900 L560 620 L1040 620 L${W} 900Z" fill="#080C0D"/>
  <rect x="560" y="300" width="480" height="320" fill="#0E1416"/>

  <!-- luce radente dalla terza finestra, a sinistra -->
  <path d="M120 120 L560 330 L560 600 L120 760Z" fill="url(#shaft)"/>
  <path d="M232 168 L262 182 L262 690 L232 712Z" fill="#C7D2D0" opacity="0.08"/>

  <!-- la banda verticale ad alto contrasto sulla parete di destra -->
  <rect x="1074" y="336" width="34" height="252" fill="#131A1C"/>
  <rect x="1074" y="336" width="9" height="252" fill="#1B2427"/>

  <!-- l'anomalia magnetica: 2,4 m sul pavimento -->
  <ellipse cx="800" cy="640" rx="150" ry="26" fill="${ACCENT}" opacity="0.05"/>
  <ellipse cx="800" cy="640" rx="66" ry="12" fill="${ACCENT}" opacity="0.09"/>

  ${vignette}
</svg>`;

/* --- 3. La lettera anticipata: busta e timbro ------------------------------- */
const lettera = `
<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}">
  ${chrome}
  <linearGradient id="desk" x1="0" y1="0" x2="0.3" y2="1">
    <stop offset="0%" stop-color="#0D1214"/>
    <stop offset="100%" stop-color="#080B0C"/>
  </linearGradient>
  <linearGradient id="carta" x1="0.1" y1="0" x2="0.9" y2="1">
    <stop offset="0%" stop-color="${PAPER}"/>
    <stop offset="100%" stop-color="#CFC5AC"/>
  </linearGradient>
  <rect width="${W}" height="${H}" fill="url(#desk)"/>
  ${grid}

  <g transform="rotate(-3.2 800 450)">
    <!-- ombra portata -->
    <rect x="446" y="278" width="716" height="392" fill="#000" opacity="0.5"/>
    <rect x="440" y="268" width="716" height="392" fill="url(#carta)"/>
    <!-- lembo della busta -->
    <path d="M440 268 L798 508 L1156 268Z" fill="#000" opacity="0.07"/>
    <path d="M440 268 L798 508 L1156 268" fill="none" stroke="${INK}" stroke-opacity="0.22" stroke-width="2"/>
    <!-- timbro circolare, parzialmente leggibile -->
    <circle cx="1012" cy="372" r="74" fill="none" stroke="${SEPIA}" stroke-width="4" opacity="0.75"/>
    <circle cx="1012" cy="372" r="58" fill="none" stroke="${SEPIA}" stroke-width="2" opacity="0.5"/>
    <line x1="944" y1="372" x2="1080" y2="372" stroke="${SEPIA}" stroke-width="3" opacity="0.55"/>
    <line x1="952" y1="344" x2="1072" y2="344" stroke="${SEPIA}" stroke-width="2" opacity="0.3"/>
    <line x1="952" y1="400" x2="1072" y2="400" stroke="${SEPIA}" stroke-width="2" opacity="0.3"/>
    <!-- righe d'indirizzo, illeggibili di proposito -->
    <rect x="512" y="556" width="290" height="7" fill="${INK}" opacity="0.28"/>
    <rect x="512" y="586" width="212" height="7" fill="${INK}" opacity="0.22"/>
    <rect x="512" y="616" width="252" height="7" fill="${INK}" opacity="0.16"/>
  </g>

  ${vignette}
</svg>`;

/** Grana: rumore monocromatico composito in `overlay`, come sul sito. */
async function grain(w, h, strength = 12) {
  const px = Buffer.alloc(w * h);
  for (let i = 0; i < px.length; i++) {
    px[i] = 128 + Math.round((Math.random() - 0.5) * strength * 2);
  }
  return sharp(px, { raw: { width: w, height: h, channels: 1 } }).png().toBuffer();
}

async function render(svg, file) {
  const noise = await grain(W, H);
  await sharp(Buffer.from(svg))
    .composite([{ input: noise, blend: 'overlay' }])
    .jpeg({ quality: 88, chromaSubsampling: '4:4:4', mozjpeg: true })
    .toFile(`${OUT}/${file}`);
  console.log('✓', file);
}

await render(campana, 'campana-di-val-vestino.jpg');
await render(corridoio, 'corridoio-4-ospedale-dismesso.jpg');
await render(lettera, 'la-lettera-anticipata.jpg');
