# WoL Bridge per Fire TV

App per Fire TV Stick che accende il PC di casa con un messaggio Telegram, anche da fuori casa.

```
Telegram (ovunque) ──► bot ──► WoL Bridge sul Fire TV ──► magic packet UDP ──► PC (via cavo)
```

L'app si collega a Telegram solo in uscita (long polling): non serve aprire porte sul router,
né usare VPN o IP pubblici.

## 1. Prepara il PC (una volta sola)

1. **BIOS/UEFI**: attiva *Wake on LAN* / *Power On by PCI-E* / *Resume by LAN*
   (il nome cambia a seconda della scheda madre). Se c'è *ErP/EuP Ready*, disattivalo.
2. **Windows → Gestione dispositivi → Schede di rete → (scheda Ethernet) → Proprietà**:
   - scheda *Risparmio energia*: spunta “Consenti al dispositivo di riattivare il computer”
     e “Consenti solo a un magic packet di riattivare il computer”;
   - scheda *Avanzate*: *Wake on Magic Packet* = Abilitato.
3. **Disattiva l'Avvio rapido**: Pannello di controllo → Opzioni risparmio energia →
   “Specifica comportamento pulsanti di alimentazione” → togli *Attiva avvio rapido*.
4. Annota il **MAC address** e l'**IP** del PC: apri `cmd` e lancia `ipconfig /all`,
   sezione della scheda Ethernet (“Indirizzo fisico” e “Indirizzo IPv4”).
   Conviene dare al PC un **IP fisso** (riservalo nel router via DHCP).

## 2. Crea il bot Telegram

1. Su Telegram apri **@BotFather** e invia `/newbot`.
2. Scegli un nome e uno username (deve finire con `bot`).
3. Copia il **token** che ti restituisce (tipo `123456789:AAH...`). È la chiave del bot: non condividerlo.

## 3. Installa l'app sul Fire TV

1. Fire TV → **Impostazioni → La mia Fire TV → Opzioni sviluppatore**
   (se non c'è: *Informazioni* → clicca 7 volte sul nome del dispositivo).
2. Attiva **Installa app sconosciute** (per l'app *Downloader*) oppure **Debug ADB**.
3. Installa l'APK in uno di questi modi:
   - **Downloader**: carica `wol-bridge.apk` da qualche parte (es. Google Drive con link
     diretto, o un tuo sito) e apri l'URL nell'app Downloader;
   - **ADB** dal PC: `adb connect <IP-del-FireTV>` e poi `adb install wol-bridge.apk`.

> ⚠️ Funziona sui Fire TV con **Fire OS** (basato su Android). I modelli con **Vega OS**
> (es. Fire TV Stick 4K Select) non installano app Android.

## 4. Configura

Apri **WoL Bridge** sul Fire TV. In alto a sinistra compare un indirizzo tipo
`http://192.168.1.23:8080`: aprilo **dal telefono** (collegato al Wi‑Fi di casa) e incolla:

- **Token** del bot
- **MAC** del PC
- **IP** del PC (facoltativo, ma serve per sapere se si è acceso)
- **Broadcast**: lascialo vuoto, viene calcolato da solo

Premi *Salva*. In alternativa puoi compilare gli stessi campi sullo schermo con il telecomando.

La pagina web è attiva solo mentre l'app è aperta sullo schermo del Fire TV.

## 5. Abbina il tuo Telegram

Sullo schermo del Fire TV compare un **codice di abbinamento** a 6 cifre.
Apri il tuo bot su Telegram e invia:

```
/start 123456
```

Da quel momento rispondi solo alle chat abbinate (puoi abbinarne più di una, ad esempio quella
del tuo partner: il codice cambia dopo ogni abbinamento). Il pulsante **Scollega utenti** le rimuove tutte.

## Comandi

| Comando | Cosa fa |
|---|---|
| `/accendi` (o il pulsante 🟢 *Accendi PC*) | invia il magic packet e ti avvisa quando il PC risponde |
| `/stato` (o 📶 *Stato PC*) | dice se il PC è acceso |
| `/aiuto` | elenco comandi |

I comandi più vecchi di 2 minuti vengono ignorati: se il Fire TV era spento, al riavvio non
accende il PC per un messaggio di ore prima.

## Note e risoluzione problemi

- **Prova in locale**: il pulsante *Prova accensione* nell'app invia subito il magic packet.
  Se il PC non si accende nemmeno così, il problema è nelle impostazioni del PC (punto 1).
- **Standby del Fire TV**: l'app gira come servizio in primo piano e tiene attivi Wi‑Fi e CPU
  per restare in ascolto. Si riavvia da sola quando il Fire TV si accende.
  Se dopo molte ore di standby il bot non risponde più, controlla in
  *Impostazioni → Preferenze → Risparmio energetico* che il Fire TV non spenga la rete.
- **“Bot usato da un altro programma”**: lo stesso token è in uso altrove (un altro script
  o un webhook impostato). Ogni token può essere letto da un solo programma alla volta.
- **Wi‑Fi ospiti / isolamento AP**: se il Fire TV è sulla rete ospiti, il pacchetto non arriva al PC.
- **Stato del PC**: viene verificato provando le porte 445, 3389, 139, 135 e 22. Se il firewall
  di Windows le blocca tutte, il PC può risultare spento anche se è acceso (l'accensione funziona comunque).

## Compilare da sorgente

Non servono Gradle né Android Studio:

```bash
sudo apt install aapt apksigner zipalign dalvik-exchange default-jdk
ANDROID_JAR=/percorso/android-30/android.jar ./build.sh
# -> build/wol-bridge.apk
```

Al primo build viene creato `wolbridge.keystore` (escluso da git). Per installare aggiornamenti
sopra la versione esistente devi firmare con lo **stesso** keystore; altrimenti disinstalla prima
la vecchia app.
