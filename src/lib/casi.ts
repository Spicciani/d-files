/**
 * Accesso alla collection `casi` e formattazione condivisa.
 *
 * Tutte le pagine passano da qui invece di chiamare `getCollection`
 * direttamente: così il filtro sulle bozze e l'ordinamento sono definiti una
 * volta sola, e nessuna pagina può dimenticarseli.
 */

import { getCollection, type CollectionEntry } from 'astro:content';

export type Caso = CollectionEntry<'casi'>;

/**
 * I casi pubblicabili, dal più recente al più vecchio.
 *
 * In produzione le bozze non escono mai; in sviluppo restano visibili, così
 * si può lavorare a un fascicolo senza pubblicarlo.
 */
export async function tuttiICasi(): Promise<Caso[]> {
  const casi = await getCollection('casi', ({ data }) => import.meta.env.DEV || !data.bozza);
  return casi.sort((a, b) => b.data.data.getTime() - a.data.data.getTime());
}

/** Gli ultimi N casi, per la home. */
export async function ultimiCasi(quanti = 3): Promise<Caso[]> {
  return (await tuttiICasi()).slice(0, quanti);
}

/** Conteggio per stato, per le statistiche dell'archivio. */
export async function conteggi() {
  const casi = await tuttiICasi();
  return {
    totale: casi.length,
    risolto: casi.filter((c) => c.data.stato === 'risolto').length,
    'in-corso': casi.filter((c) => c.data.stato === 'in-corso').length,
    irrisolto: casi.filter((c) => c.data.stato === 'irrisolto').length,
  };
}

/** Data in cifre, come sui timbri: 12.03.2026. */
export function dataBreve(d: Date): string {
  return new Intl.DateTimeFormat('it-IT', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
  })
    .format(d)
    .replaceAll('/', '.');
}

/** Data per esteso, per il corpo del testo: 12 marzo 2026. */
export function dataEstesa(d: Date): string {
  return new Intl.DateTimeFormat('it-IT', {
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(d);
}

/** Valore per l'attributo `datetime` di `<time>`: 2026-03-12. */
export function dataISO(d: Date): string {
  return d.toISOString().slice(0, 10);
}
