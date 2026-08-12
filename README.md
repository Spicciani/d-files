# D-Files

Sito statico in italiano — archivio d'indagine sui fenomeni anomali.
Astro 7 · TypeScript strict · deploy su Cloudflare Workers.

**Stato: scaffold.** Impianto, design system e layout sono pronti; le pagine
di contenuto non sono ancora scritte. La home è un segnaposto.

## Comandi

| Comando              | Cosa fa                                              |
| -------------------- | ---------------------------------------------------- |
| `npm run dev`        | Dev server su http://localhost:4321                   |
| `npm run build`      | Build di produzione in `dist/`                        |
| `npm run preview`    | Anteprima della build nel runtime Workers             |
| `npm run check`      | Diagnostica TypeScript e Astro                        |
| `npm run deploy`     | Build + `wrangler deploy`                             |
| `npm run cf-typegen` | Rigenera i tipi dei binding da `wrangler.jsonc`       |

## Struttura

```
src/
├─ components/
│  └─ BaseHead.astro     Tutto il <head>: title, description, canonical,
│                        Open Graph, Twitter card, favicon, JSON-LD.
├─ layouts/
│  └─ BaseLayout.astro   Scheletro di pagina + strati di atmosfera.
│                        Slot: head, header, default, footer.
├─ pages/
│  ├─ index.astro        Home (segnaposto).
│  └─ api/
│     └─ segnalazione.ts Endpoint on-demand del modulo (stub 501).
├─ styles/
│  ├─ global.css         Punto d'ingresso: importa gli altri tre, poi
│  │                     stili di elemento e primitive riusabili.
│  ├─ tokens.css         Design system: colori, tipografia, spaziature.
│  ├─ reset.css          Reset minimo.
│  ├─ fonts.css          @font-face self-hosted.
│  └─ fonts/             I .woff2 versionati.
└─ consts.ts             Costanti d'identità (URL, nome, descrizione).
```

### Dove mettere le cose

- **Un valore di design** (colore, dimensione, spaziatura) → `tokens.css`.
  Nei componenti solo `var(--…)`, mai hex o px grezzi.
- **Uno stile che si ripete in più sezioni** → primitive in `global.css`.
- **Uno stile di una sola sezione** → `<style>` del componente: Astro lo scopa
  da solo, non serve prefissare le classi.

## Design system

Token in [`src/styles/tokens.css`](src/styles/tokens.css), commentati uno per
uno. In sintesi: tema unico scuro, accento ciano fosforo `#79E7D8`, contrappunto
carta/inchiostro per gli estratti di rapporto, **raggio 0 ovunque** e bordi da
1px. Newsreader per titoli e prosa, IBM Plex Mono per tutto ciò che è dato
(ID, stati, coordinate, timbri).

### Font

Self-hosted, non da Google Fonts: niente terze parti, niente richieste
cross-origin, niente flash da handshake esterno. I `.woff2` stanno in
`src/styles/fonts/` (non in `public/`) così Vite li fingerprinta e finiscono
in `_astro/`, dove l'adapter Cloudflare inietta `Cache-Control: immutable`.

Subset: `latin` + `latin-ext`. Newsreader è variabile sull'asse peso
(200–800, un file per stile); di IBM Plex Mono ci sono solo i pesi 400/500/600.

Origine: pacchetti npm `@fontsource`, tenuti in `devDependencies` come sorgente
dei file. Per aggiornarli, ricopiare i `.woff2` dalle rispettive cartelle
`files/`.

## SEO

- `site` in `astro.config.mjs` alimenta canonical, Open Graph e sitemap. **Va
  aggiornato quando il dominio definitivo sostituisce il `workers.dev`**, in
  `astro.config.mjs`, `src/consts.ts` e `public/robots.txt`.
- Canonical normalizzati senza slash finale (`trailingSlash: 'never'`).
- Sitemap generata in build a `/sitemap-index.xml`, dichiarata in `robots.txt`
  e in `<head>`. Gli endpoint `/api/` sono esclusi.
- JSON-LD: prop `jsonLd` del layout per il caso normale, slot `head` per
  quello che va scritto a mano.

**Da fare prima di andare online:** mancano `public/og-default.png` (1200×630),
`public/favicon.ico` e `public/apple-touch-icon.png`, referenziati in
`BaseHead.astro`. C'è solo `favicon.svg`.

## Modalità ibrida

`output: 'static'` + adapter Cloudflare. In Astro non esiste più
`output: 'hybrid'`: questa **è** la modalità ibrida. Tutte le pagine sono
pre-renderizzate in build; le singole route che devono girare a ogni richiesta
si tirano fuori dal prerender con:

```ts
export const prerender = false;
```

Vedi [`src/pages/api/segnalazione.ts`](src/pages/api/segnalazione.ts).

Astro blocca di suo le POST cross-origin: un `curl` senza header `Origin`
riceve `403`. Non è un bug, è `security.checkOrigin`.

## Deploy

`npm run deploy` (build + `wrangler deploy`).

Nota sul prodotto: dalla v14 `@astrojs/cloudflare` punta a **Workers**, non più
a Pages — Cloudflare ha unificato i due. Per un sito statico il risultato è lo
stesso (asset serviti dall'edge senza invocare il Worker), ma il deploy si fa
da CLI e non dalla dashboard di Pages.

Il nome del Worker in `wrangler.jsonc` determina il sottodominio:
`contact` + account `d-files-info` = `contact.d-files-info.workers.dev`.
Rinominandolo va aggiornato anche `site` in `astro.config.mjs`.

### Messaggi di build innocui

Il prerender gira dentro workerd, che prova a contattare l'API di Cloudflare
per popolare `Request.cf`. Senza rete esce un `Error: Request was cancelled` e
un fallback a un placeholder: la build **non** fallisce. Per evitarlo del tutto
in CI, si può pre-renderizzare in Node:

```js
adapter: cloudflare({ prerenderEnvironment: 'node' })
```

`compatibility_date` in `wrangler.jsonc` non deve superare la data supportata
dal binario workerd installato, altrimenti la build fallisce in locale.
Alzarla va fatto insieme a un `npm update wrangler`.
