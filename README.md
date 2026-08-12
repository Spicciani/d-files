# D-Files

Sito statico in italiano — archivio d'indagine sui fenomeni anomali.
Astro 7 · TypeScript strict · deploy su Cloudflare Workers.

**Stato:** sito completo con contenuti segnaposto. Manca solo il backend del
modulo di segnalazione.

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
│  ├─ BaseHead.astro     Tutto il <head>: title, description, canonical,
│  │                     Open Graph, Twitter card, favicon, JSON-LD.
│  ├─ SiteHeader.astro   Navigazione (default dello slot `header`).
│  ├─ SiteFooter.astro   Piede (default dello slot `footer`).
│  ├─ CasoCard.astro     Card di un fascicolo.
│  ├─ StatoBadge.astro   Etichetta di stato.
│  └─ Briciole.astro     Breadcrumb visibili.
├─ layouts/
│  └─ BaseLayout.astro   Scheletro di pagina + strati di atmosfera.
│                        Slot: head, header, default, footer.
├─ content.config.ts     Schema della collection `casi`.
├─ content/casi/         Un Markdown per fascicolo. Il nome del file è lo slug.
├─ lib/
│  ├─ casi.ts            Accesso alla collection, conteggi, formato date.
│  └─ seo.ts             Costruttori JSON-LD (grafo sitewide, Article,
│                        BreadcrumbList, CollectionPage).
├─ assets/casi/          Copertine (ottimizzate da astro:assets).
├─ pages/
│  ├─ index.astro        Home
│  ├─ casi/index.astro   Archivio con filtro per stato
│  ├─ casi/[slug].astro  Scheda del fascicolo
│  ├─ chi-sono.astro     Persona e metodo
│  ├─ segnala.astro      Modulo (solo markup)
│  ├─ 404.astro          Pagina d'errore
│  └─ api/
│     └─ segnalazione.ts Endpoint on-demand del modulo (stub 501).
├─ styles/
│  ├─ global.css         Punto d'ingresso: importa gli altri tre, poi
│  │                     stili di elemento e primitive riusabili.
│  ├─ tokens.css         Design system: colori, tipografia, spaziature.
│  ├─ reset.css          Reset minimo.
│  ├─ fonts.css          @font-face self-hosted.
│  └─ fonts/             I .woff2 versionati.
└─ consts.ts             Identità del sito, navigazione, stati dei fascicoli.

scripts/                 Generatori delle immagini segnaposto (vedi sotto).
```

## Contenuti

Un fascicolo è un file Markdown in `src/content/casi/`. Il nome del file è lo
slug dell'URL. Lo schema è in [`src/content.config.ts`](src/content.config.ts) e
la build fallisce se il frontmatter non lo rispetta — compresa la copertina, che
deve esistere davvero.

Campi: `protocollo`, `titolo`, `data`, `luogo`, `coordinate?`, `stato`,
`riassunto`, `tag`, `copertina`, `copertinaAlt`, `rilevazioni`, `testimoni?`,
`bozza`.

`stato` è uno fra `risolto`, `in-corso`, `irrisolto`. Le etichette e i colori
corrispondenti stanno in `STATI` dentro `src/consts.ts`: sono un'unica fonte,
usata da badge, filtri e conteggi.

`bozza: true` esclude il fascicolo dalla build di produzione ma lo lascia
visibile in `npm run dev`.

**I tre casi presenti sono segnaposto**: scritti per popolare l'archivio e
mostrare i tre stati, non sono indagini reali.

### Immagini

Anche le copertine e l'immagine OG sono segnaposto, generate da script:

```bash
node scripts/genera-copertine.mjs   # 3 copertine astratte in src/assets/casi/
node scripts/genera-og.mjs          # public/og-default.png + icone
```

Le copertine sono grafiche vettoriali renderizzate con sharp. L'immagine OG
passa invece da Chromium, perché contiene testo e va composta con i font veri
del progetto. Sostituendo i file, gli script non servono più.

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
- Ogni pagina ha `title` e `description` propri, un solo `<h1>` e canonical
  assoluto normalizzato senza slash finale (`trailingSlash: 'never'`).
- Sitemap generata in build a `/sitemap-index.xml`, dichiarata in `robots.txt`
  e in `<head>`. Include tutte le pagine e tutti i casi; esclude `/api/`.
- **JSON-LD.** Il grafo sitewide (`Organization` + `Person` + `WebSite`,
  collegati per `@id`) esce da `BaseHead` su ogni pagina. Gli schemi di pagina
  si aggiungono con la prop `jsonLd`: `Article` sui casi, `CollectionPage`
  sull'archivio, `AboutPage` su chi sono, `BreadcrumbList` ovunque tranne la
  home. I costruttori stanno in [`src/lib/seo.ts`](src/lib/seo.ts).
- **Immagini OG dei casi**: generate con `getImage()`, non prese da
  `copertina.src`. Quest'ultimo punta al sorgente, che in build non viene mai
  emesso — il risultato sarebbe un'anteprima social rotta.
- Le immagini passano da `astro:assets`: WebP con `srcset` per la pagina,
  JPEG 1200×630 per le anteprime social.

Uno script di verifica (`title`/`description` unici, un solo H1, canonical
assoluti, OG e JSON-LD presenti) va eseguito sull'HTML di `dist/` dopo il
build — utile come controllo prima di ogni deploy.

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
