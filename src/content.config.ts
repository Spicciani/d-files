import { defineCollection } from 'astro:content';
import { glob } from 'astro/loaders';
/* `z` da 'astro:content' è deprecato in Astro 7 e non infera più lo schema
   (`getCollection` tornerebbe `any`). Si importa da 'astro/zod', che è la
   stessa istanza di zod usata da `InferEntrySchema` nei tipi generati in
   `.astro/content.d.ts`: importarla da un altro punto darebbe due identità
   di tipo diverse e l'inferenza si perderebbe di nuovo. */
import { z } from 'astro/zod';

/**
 * Collection `casi` — i fascicoli dell'archivio.
 *
 * Un file Markdown per caso in `src/content/casi/`. Il nome del file è lo
 * slug dell'URL (`/casi/<nome-file>`), quindi va scritto come vogliamo che
 * appaia: minuscolo, senza accenti, parole separate da trattini.
 */
const casi = defineCollection({
  loader: glob({ pattern: '**/*.md', base: './src/content/casi' }),

  /* `image()` valida il percorso e restituisce i metadati che servono a
     <Image /> per generare srcset e per evitare il layout shift. */
  schema: ({ image }) =>
    z.object({
      /** Numero di protocollo, es. "D-F/2026/041". Mostrato in monospace. */
      protocollo: z.string(),
      titolo: z.string(),
      /** Data di chiusura, o dell'ultimo aggiornamento se il caso è aperto. */
      data: z.coerce.date(),
      luogo: z.string(),
      /** Coordinate decimali, opzionali: non tutte le segnalazioni ne hanno. */
      coordinate: z.string().optional(),
      stato: z.enum(['risolto', 'in-corso', 'irrisolto']),
      /** Una o due frasi. Usate nelle card, nell'indice e come meta description. */
      riassunto: z.string(),
      tag: z.array(z.string()),
      copertina: image(),
      /** Alt della copertina: obbligatorio, non è decorativa. */
      copertinaAlt: z.string(),
      /** Strumenti impiegati, per la scheda tecnica del fascicolo. */
      rilevazioni: z.array(z.string()).default([]),
      testimoni: z.number().int().nonnegative().optional(),
      /** Esclude il caso dalla build: bozze non ancora pubblicabili. */
      bozza: z.boolean().default(false),
    }),
});

export const collections = { casi };
