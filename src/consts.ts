/**
 * Costanti d'identità del sito.
 *
 * Unico posto in cui vivono i valori che finiscono nei meta tag: il layout
 * li usa come default, le pagine li sovrascrivono caso per caso.
 */

/** URL canonico di produzione. Duplicato in `astro.config.mjs` (`site`),
 *  che non può importare questo modulo a runtime senza complicare la build. */
export const SITE_URL = 'https://contact.d-files-info.workers.dev';

/** Nome del sito: usato nel `<title>` come suffisso e in `og:site_name`. */
export const SITE_NAME = 'D-Files';

/** Descrizione di default, ~155 caratteri per non essere troncata in SERP. */
export const SITE_DESCRIPTION =
  "Archivio indipendente d'indagine sui fenomeni anomali: segnalazioni ridotte a misure, dati e verifiche ripetibili. Rapporti pubblici per intero.";

/** Lingua del sito. Usata in `<html lang>` e in `og:locale`. */
export const SITE_LANG = 'it';
export const SITE_LOCALE = 'it_IT';

/** Immagine di anteprima social di default (1200×630), relativa a `public/`.
 *  TODO: sostituire il placeholder con l'artwork definitivo. */
export const SITE_OG_IMAGE = '/og-default.png';

/** Titolo della home: senza suffisso, perché il nome è già nel titolo. */
export const SITE_TITLE_DEFAULT = "D-Files — Archivio d'indagine sui fenomeni anomali";
