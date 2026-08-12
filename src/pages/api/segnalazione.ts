import type { APIRoute } from 'astro';

/**
 * Endpoint del modulo di segnalazione — SEGNAPOSTO.
 *
 * Esiste per due ragioni:
 *  1. dimostrare il pattern ibrido: questa route gira sul Worker a ogni
 *     richiesta, mentre tutto il resto del sito resta HTML statico;
 *  2. verificare che la build produca davvero un Worker e non solo asset.
 *
 * La logica vera (validazione, anti-abuso, persistenza, ricevuta) non è
 * ancora scritta: finché non lo è, l'endpoint risponde 501 invece di
 * fingere un successo.
 */

// Questa riga è ciò che rende la route on-demand: senza, verrebbe
// pre-renderizzata a build time come tutte le altre.
export const prerender = false;

export const POST: APIRoute = async () => {
  return new Response(
    JSON.stringify({
      ok: false,
      error: 'not_implemented',
      message: 'Endpoint non ancora attivo.',
    }),
    {
      status: 501,
      headers: {
        'content-type': 'application/json; charset=utf-8',
        // Nulla di questa risposta va messo in cache.
        'cache-control': 'no-store',
      },
    },
  );
};
