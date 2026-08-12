/**
 * Costanti d'identità del sito.
 *
 * Unico posto in cui vivono i valori che finiscono nei meta tag e nei dati
 * strutturati: il layout li usa come default, le pagine li sovrascrivono
 * caso per caso.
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

/** Immagine di anteprima social di default (1200×630), relativa a `public/`. */
export const SITE_OG_IMAGE = '/og-default.png';

/** Titolo della home: senza suffisso, perché il nome è già nel titolo. */
export const SITE_TITLE_DEFAULT = "D-Files — Archivio d'indagine sui fenomeni anomali";

/**
 * Il curatore.
 *
 * Il sito è dichiaratamente anonimo, ma i dati strutturati hanno comunque
 * bisogno di un autore: `Person` senza `name` reale è legittimo — quello che
 * conta per Google è che l'entità sia identificabile e stabile nel tempo,
 * non che sia nominata. `@id` è l'ancora che la rende tale.
 */
export const AUTHOR = {
  name: 'Il curatore di D-Files',
  /** Identificatore stabile dell'entità Person, non una pagina navigabile. */
  id: `${SITE_URL}/#curatore`,
  url: `${SITE_URL}/chi-sono`,
  jobTitle: 'Ricercatore indipendente',
  description:
    "Ricercatore indipendente. Raccoglie segnalazioni di fenomeni anomali e le sottopone a misura, verifica e replica. Pubblica i rapporti per intero, anche quando la conclusione è «non spiegato».",
} as const;

/** Navigazione principale, condivisa fra header e footer. */
export const NAV = [
  { href: '/casi', label: 'Casi' },
  { href: '/chi-sono', label: 'Chi sono' },
  { href: '/segnala', label: 'Segnala' },
] as const;

/**
 * Gli stati di un fascicolo, con etichetta e colore.
 *
 * Le chiavi corrispondono all'enum dello schema in `src/content.config.ts`:
 * cambiarle qui senza cambiarle là rompe la build, che è il comportamento
 * voluto.
 */
export const STATI = {
  risolto: {
    label: 'Risolto',
    /** Testo per lettori di schermo e per la descrizione lunga. */
    descrizione: 'Causa identificata e verificata.',
    colore: 'var(--color-accent)',
    bordo: 'var(--color-accent-border)',
  },
  'in-corso': {
    label: 'In corso',
    descrizione: 'Indagine aperta, misure raccolte, nessuna conclusione.',
    colore: 'var(--color-paper)',
    bordo: '#3A382F',
  },
  irrisolto: {
    label: 'Irrisolto',
    descrizione: 'Indagine conclusa senza spiegazione dimostrabile.',
    colore: 'var(--color-text-secondary-dim)',
    bordo: '#28322F',
  },
} as const;

export type Stato = keyof typeof STATI;
