// @ts-check
import { defineConfig } from 'astro/config';
import sitemap from '@astrojs/sitemap';
import cloudflare from '@astrojs/cloudflare';

// https://astro.build/config
export default defineConfig({
  /**
   * URL di produzione. Serve a due cose che sbagliano in silenzio se manca:
   * gli URL assoluti della sitemap e i canonical/Open Graph del layout.
   * Da aggiornare quando il dominio definitivo sostituisce il workers.dev.
   */
  site: 'https://contact.d-files-info.workers.dev',

  /**
   * Modalità ibrida.
   *
   * In Astro non esiste più `output: 'hybrid'`: `'static'` + adapter è la
   * modalità ibrida. Tutte le pagine sono pre-renderizzate a build time; le
   * singole route che devono girare sul server (il POST del modulo di
   * segnalazione) si tirano fuori dal prerender con:
   *
   *     export const prerender = false;
   *
   * Vedi `src/pages/api/segnalazione.ts` per il pattern.
   */
  output: 'static',

  adapter: cloudflare({
    /**
     * Le immagini vengono ottimizzate in build da Sharp e servite come file
     * statici: nessuna trasformazione a runtime, quindi nessun costo per
     * richiesta e nessuna dipendenza da Cloudflare Images.
     */
    imageService: 'compile',
  }),

  integrations: [
    sitemap({
      /**
       * Fuori dalla sitemap: gli endpoint API (non sono pagine) e tutto ciò
       * che è marcato come non indicizzabile.
       */
      filter: (page) => !page.includes('/api/'),
      changefreq: 'weekly',
      /**
       * Niente `lastmod` globale: sarebbe la data di build, e direbbe ai
       * crawler che ogni pagina è cambiata a ogni deploy. Quando le schede
       * caso avranno una data propria, va passata per pagina via
       * `serialize()`.
       */
    }),
  ],

  /**
   * URL senza slash finale, coerenti con i canonical calcolati in BaseHead.
   * Un solo URL per pagina = niente contenuto duplicato agli occhi dei crawler.
   */
  trailingSlash: 'never',

  build: {
    /** `directory` genera /pagina/index.html, servito da Cloudflare come /pagina. */
    format: 'directory',

    /**
     * I fogli di stile sotto i 4 KB finiscono inline nell'HTML: una richiesta
     * in meno prima del primo render. Sopra quella soglia restano file a sé,
     * cacheabili fra le pagine.
     */
    inlineStylesheets: 'auto',
  },
});
