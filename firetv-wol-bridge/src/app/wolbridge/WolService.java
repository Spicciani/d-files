package app.wolbridge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.InetAddress;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Servizio in primo piano: resta in ascolto del bot Telegram (long polling)
 * e quando riceve "accendi" invia il magic packet sulla rete di casa.
 */
public class WolService extends Service {
    private static final String CHANNEL = "wol";
    private static final String KEYBOARD =
        "{\"keyboard\":[[{\"text\":\"🟢 Accendi PC\"},{\"text\":\"📶 Stato PC\"}]],"
            + "\"resize_keyboard\":true,\"is_persistent\":true}";
    /** Comandi più vecchi di così (es. inviati mentre il Fire TV era spento) vengono ignorati. */
    private static final long MAX_AGE_SEC = 120;

    private volatile boolean stopping;
    private Thread worker;
    private volatile Telegram tg;
    private PowerManager.WakeLock wakeLock;
    private WifiManager.WifiLock wifiLock;

    static void start(Context c) {
        Intent i = new Intent(c, WolService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i);
        else c.startService(i);
    }

    static void restart(Context c) {
        c.stopService(new Intent(c, WolService.class));
        start(c);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        startForeground(1, buildNotification());
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "wolbridge:poll");
        wakeLock.acquire();
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
        if (wm != null) {
            wifiLock = wm.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "wolbridge:wifi");
            wifiLock.acquire();
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (worker == null) {
            worker = new Thread(new Runnable() {
                @Override public void run() { loop(); }
            }, "telegram-poll");
            worker.start();
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopping = true;
        Telegram t = tg;
        if (t != null) t.abort();
        if (worker != null) worker.interrupt();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        if (wifiLock != null && wifiLock.isHeld()) wifiLock.release();
        EventLog.serviceState = "Servizio fermo";
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(CHANNEL, "WoL Bridge", NotificationManager.IMPORTANCE_LOW));
            b = new Notification.Builder(this, CHANNEL);
        } else {
            b = new Notification.Builder(this);
        }
        PendingIntent pi = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
            Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return b.setContentTitle("WoL Bridge attivo")
            .setContentText("In ascolto dei comandi Telegram")
            .setSmallIcon(android.R.drawable.ic_lock_power_off)
            .setContentIntent(pi)
            .setOngoing(true)
            .build();
    }

    // ------------------------------------------------------------------ polling

    private void loop() {
        Config cfg = new Config(this);
        long backoff = 2000;
        boolean announced = false;
        while (!stopping) {
            if (!cfg.isConfigured()) {
                EventLog.serviceState = "In attesa di configurazione (token e MAC)";
                sleep(5000);
                continue;
            }
            Telegram t = tg;
            if (t == null) { t = new Telegram(cfg.token()); tg = t; }
            try {
                if (!announced) {
                    registerCommands(t);
                    announced = true;
                    EventLog.add("Collegato a Telegram");
                }
                Map<String, String> p = new LinkedHashMap<>();
                p.put("offset", String.valueOf(cfg.offset()));
                p.put("timeout", "50");
                p.put("allowed_updates", "[\"message\"]");
                EventLog.serviceState = "In ascolto su Telegram";
                JSONArray updates = t.call("getUpdates", p, 65000).getJSONArray("result");
                for (int i = 0; i < updates.length(); i++) {
                    JSONObject u = updates.getJSONObject(i);
                    cfg.setOffset(u.getLong("update_id") + 1);
                    JSONObject msg = u.optJSONObject("message");
                    if (msg != null) handle(cfg, t, msg);
                }
                backoff = 2000;
            } catch (Telegram.TelegramException e) {
                if (stopping) break;
                if (e.code == 401 || e.code == 404) {
                    EventLog.serviceState = "Token del bot non valido";
                    EventLog.add("Token rifiutato da Telegram: " + e.getMessage());
                    sleep(60000);
                } else if (e.code == 409) {
                    EventLog.serviceState = "Bot usato da un altro programma (webhook o altra app)";
                    EventLog.add("Conflitto: " + e.getMessage());
                    sleep(30000);
                } else {
                    EventLog.add("Errore Telegram: " + e.getMessage());
                    sleep(backoff);
                }
                announced = false;
                tg = null;
            } catch (Exception e) {
                if (stopping) break;
                EventLog.serviceState = "Rete non disponibile, riprovo…";
                EventLog.add("Errore rete: " + e.getClass().getSimpleName());
                sleep(backoff);
                backoff = Math.min(backoff * 2, 60000);
                tg = null;
            }
        }
    }

    private void registerCommands(Telegram t) throws Exception {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("commands", "[{\"command\":\"accendi\",\"description\":\"Accende il PC (Wake-on-LAN)\"},"
            + "{\"command\":\"stato\",\"description\":\"Controlla se il PC è acceso\"},"
            + "{\"command\":\"aiuto\",\"description\":\"Mostra i comandi\"}]");
        t.call("setMyCommands", p, 20000);
    }

    private void handle(Config cfg, Telegram t, JSONObject msg) {
        long chatId = msg.optJSONObject("chat") != null ? msg.optJSONObject("chat").optLong("id") : 0;
        String text = msg.optString("text", "").trim();
        long age = System.currentTimeMillis() / 1000 - msg.optLong("date", 0);
        if (chatId == 0 || text.isEmpty()) return;
        if (age > MAX_AGE_SEC) {
            EventLog.add("Ignorato messaggio vecchio di " + age + "s");
            return;
        }

        String[] parts = text.split("\\s+", 2);
        String cmd = parts[0].toLowerCase(Locale.ITALY);
        int at = cmd.indexOf('@');
        if (at > 0) cmd = cmd.substring(0, at);
        String arg = parts.length > 1 ? parts[1].trim() : "";
        String lower = text.toLowerCase(Locale.ITALY);

        if (!cfg.chats().contains(chatId)) {
            if (cmd.equals("/start") && arg.equals(cfg.pairCode())) {
                cfg.addChat(chatId);
                cfg.newPairCode();
                EventLog.add("Nuovo utente abbinato (chat " + chatId + ")");
                t.send(chatId, "✅ Abbinamento riuscito! Da ora puoi accendere il PC da qui.\n\n" + help(), KEYBOARD);
            } else {
                EventLog.add("Messaggio da chat non autorizzata " + chatId);
                t.send(chatId, "🔒 Non sei autorizzato.\nApri WoL Bridge sul Fire TV e invia qui:\n/start <codice mostrato sullo schermo>", null);
            }
            return;
        }

        if (cmd.equals("/accendi") || cmd.equals("/wake") || lower.contains("accendi")) {
            wake(cfg, t, chatId);
        } else if (cmd.equals("/stato") || cmd.equals("/status") || lower.contains("stato")) {
            status(cfg, t, chatId);
        } else {
            t.send(chatId, help(), KEYBOARD);
        }
    }

    private static String help() {
        return "Comandi:\n"
            + "/accendi – accende il PC\n"
            + "/stato – controlla se il PC è acceso\n"
            + "/aiuto – mostra questo messaggio";
    }

    private void wake(final Config cfg, final Telegram t, final long chatId) {
        final String ip = cfg.pcIp();
        if (!ip.isEmpty() && PcCheck.isOnline(ip)) {
            t.send(chatId, "💻 Il PC risulta già acceso.", KEYBOARD);
            EventLog.add("Richiesta accensione: PC già acceso");
            return;
        }
        try {
            List<InetAddress> targets = WakeOnLan.send(cfg.mac(), cfg.broadcast());
            StringBuilder dest = new StringBuilder();
            for (InetAddress a : targets) { if (dest.length() > 0) dest.append(", "); dest.append(a.getHostAddress()); }
            EventLog.add("Magic packet inviato a " + cfg.mac() + " via " + dest);
            t.send(chatId, "📨 Magic packet inviato a " + cfg.mac()
                + (ip.isEmpty() ? "." : ".\nTi avviso appena il PC risponde…"), KEYBOARD);
        } catch (Exception e) {
            EventLog.add("Invio WoL fallito: " + e.getMessage());
            t.send(chatId, "❌ Invio non riuscito: " + e.getMessage(), KEYBOARD);
            return;
        }
        if (ip.isEmpty()) return;
        new Thread(new Runnable() {
            @Override public void run() {
                long deadline = System.currentTimeMillis() + 180000;
                while (System.currentTimeMillis() < deadline && !stopping) {
                    sleep(5000);
                    if (PcCheck.isOnline(ip)) {
                        EventLog.add("PC online");
                        t.send(chatId, "✅ Il PC è acceso e raggiungibile (" + ip + ").", KEYBOARD);
                        return;
                    }
                }
                if (!stopping) {
                    EventLog.add("PC non risponde dopo 3 minuti");
                    t.send(chatId, "⚠️ Dopo 3 minuti il PC non risponde ancora. Riprova con /accendi o controlla le impostazioni WoL del PC.", KEYBOARD);
                }
            }
        }, "wake-watch").start();
    }

    private void status(Config cfg, Telegram t, long chatId) {
        String ip = cfg.pcIp();
        if (ip.isEmpty()) {
            t.send(chatId, "ℹ️ Imposta l'IP del PC nell'app sul Fire TV per controllare lo stato.", KEYBOARD);
            return;
        }
        boolean on = PcCheck.isOnline(ip);
        EventLog.add("Stato richiesto: " + (on ? "acceso" : "spento"));
        t.send(chatId, on ? "🟢 Il PC è acceso (" + ip + ")." : "⚫ Il PC sembra spento o in sospensione.", KEYBOARD);
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { }
    }
}
