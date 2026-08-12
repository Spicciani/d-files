/**
 * Costruttori di dati strutturati (JSON-LD).
 *
 * Stanno qui e non nei componenti perché gli schemi si incastrano fra loro:
 * l'`Article` di un caso punta all'`@id` della Person, che è definito una
 * volta sola nel grafo sitewide. Tenere i costruttori insieme rende evidente
 * quando un `@id` cambia e cosa si rompe.
 */

import { AUTHOR, SITE_DESCRIPTION, SITE_NAME, SITE_URL } from '../consts';

/** Trasforma un percorso in URL assoluto. I crawler non risolvono i relativi. */
export function assoluto(path: string): string {
  return new URL(path, SITE_URL).href;
}

/** `@id` stabili delle entità sitewide, referenziati dagli altri schemi. */
export const ID = {
  organizzazione: `${SITE_URL}/#organizzazione`,
  sito: `${SITE_URL}/#sito`,
  persona: AUTHOR.id,
} as const;

/**
 * Grafo sitewide: Organization + Person + WebSite, emesso su ogni pagina.
 *
 * Un solo `@graph` invece di tre script separati: così le entità possono
 * riferirsi l'una all'altra per `@id` e i crawler le trattano come un unico
 * insieme coerente, invece di tre frammenti scollegati.
 */
export function grafoSitewide() {
  return {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'Organization',
        '@id': ID.organizzazione,
        name: SITE_NAME,
        url: SITE_URL,
        description: SITE_DESCRIPTION,
        founder: { '@id': ID.persona },
        logo: {
          '@type': 'ImageObject',
          url: assoluto('/apple-touch-icon.png'),
          width: 180,
          height: 180,
        },
      },
      {
        '@type': 'Person',
        '@id': ID.persona,
        name: AUTHOR.name,
        url: AUTHOR.url,
        jobTitle: AUTHOR.jobTitle,
        description: AUTHOR.description,
        knowsAbout: [
          'Indagine sui fenomeni anomali',
          'Metodo scientifico',
          'Scetticismo',
          'Acustica',
          'Analisi documentale',
        ],
      },
      {
        '@type': 'WebSite',
        '@id': ID.sito,
        url: SITE_URL,
        name: SITE_NAME,
        description: SITE_DESCRIPTION,
        inLanguage: 'it-IT',
        publisher: { '@id': ID.organizzazione },
      },
    ],
  };
}

/** Schema `Article` di una scheda caso. */
export function schemaCaso(caso: {
  slug: string;
  titolo: string;
  riassunto: string;
  data: Date;
  immagine: string;
  tag: readonly string[];
  luogo: string;
}) {
  const url = assoluto(`/casi/${caso.slug}`);
  return {
    '@context': 'https://schema.org',
    '@type': 'Article',
    '@id': `${url}#articolo`,
    headline: caso.titolo,
    description: caso.riassunto,
    /* I rapporti non vengono riscritti dopo la pubblicazione: le due date
       coincidono finché non ci sarà un campo `aggiornato` nel frontmatter. */
    datePublished: caso.data.toISOString(),
    dateModified: caso.data.toISOString(),
    author: { '@id': ID.persona },
    publisher: { '@id': ID.organizzazione },
    image: assoluto(caso.immagine),
    url,
    mainEntityOfPage: { '@type': 'WebPage', '@id': url },
    inLanguage: 'it-IT',
    keywords: caso.tag.join(', '),
    contentLocation: { '@type': 'Place', name: caso.luogo },
    isPartOf: { '@id': ID.sito },
  };
}

/** Elemento di briciole di pane: etichetta + percorso relativo. */
export interface Briciola {
  label: string;
  href: string;
}

/**
 * `BreadcrumbList`. La home è sempre il primo elemento, quindi va passata
 * solo la parte che segue.
 */
export function schemaBriciole(briciole: readonly Briciola[]) {
  const tutte = [{ label: 'Home', href: '/' }, ...briciole];
  return {
    '@context': 'https://schema.org',
    '@type': 'BreadcrumbList',
    itemListElement: tutte.map((b, i) => ({
      '@type': 'ListItem',
      position: i + 1,
      name: b.label,
      item: assoluto(b.href),
    })),
  };
}

/** Schema `CollectionPage` per l'indice dell'archivio. */
export function schemaArchivio(casi: readonly { slug: string; titolo: string }[]) {
  return {
    '@context': 'https://schema.org',
    '@type': 'CollectionPage',
    '@id': `${assoluto('/casi')}#archivio`,
    name: 'Archivio dei casi',
    isPartOf: { '@id': ID.sito },
    inLanguage: 'it-IT',
    mainEntity: {
      '@type': 'ItemList',
      numberOfItems: casi.length,
      itemListElement: casi.map((c, i) => ({
        '@type': 'ListItem',
        position: i + 1,
        name: c.titolo,
        url: assoluto(`/casi/${c.slug}`),
      })),
    },
  };
}
