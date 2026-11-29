package app.wolbridge;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;

/**
 * Pagina web di configurazione sulla rete di casa (porta 8080), attiva solo
 * mentre l'app è aperta sullo schermo: serve a incollare token e MAC dal telefono
 * invece di digitarli con il telecomando.
 */
final class ConfigServer implements Runnable {
    static final int PORT = 8080;

    interface Listener { void onSaved(); }

    private final Context ctx;
    private final Listener listener;
    private volatile ServerSocket server;
    private Thread thread;

    ConfigServer(Context ctx, Listener listener) {
        this.ctx = ctx.getApplicationContext();
        this.listener = listener;
    }

    void start() {
        thread = new Thread(this, "config-http");
        thread.start();
    }

    void stop() {
        try { if (server != null) server.close(); } catch (Exception ignored) { }
    }

    @Override
    public void run() {
        try {
            server = new ServerSocket(PORT);
            while (!server.isClosed()) {
                Socket s = server.accept();
                try { serve(s); } catch (Exception e) { /* richiesta malformata */ } finally { s.close(); }
            }
        } catch (Exception e) {
            if (server == null || !server.isClosed()) EventLog.add("Pagina web non avviata: " + e.getMessage());
        }
    }

    private void serve(Socket s) throws Exception {
        s.setSoTimeout(5000);
        InputStream in = new BufferedInputStream(s.getInputStream());
        String requestLine = readLine(in);
        if (requestLine == null) return;
        int contentLength = 0;
        String line;
        while ((line = readLine(in)) != null && !line.isEmpty()) {
            if (line.toLowerCase().startsWith("content-length:")) {
                contentLength = Math.min(8192, Integer.parseInt(line.substring(15).trim()));
            }
        }
        Config cfg = new Config(ctx);
        String msg = "";
        if (requestLine.startsWith("POST")) {
            byte[] body = new byte[contentLength];
            int read = 0;
            try {
                while (read < contentLength) {
                    int n = in.read(body, read, contentLength - read);
                    if (n < 0) break;
                    read += n;
                }
            } catch (SocketTimeoutException ignored) { }
            Map<String, String> f = parseForm(new String(body, 0, read, "UTF-8"));
            String mac = f.get("mac");
            try {
                if (mac != null && !mac.trim().isEmpty()) WakeOnLan.parseMac(mac);
                cfg.save(f.get("token"), mac, f.get("pc_ip"), f.get("broadcast"));
                EventLog.add("Configurazione aggiornata dalla pagina web");
                msg = "<p class=ok>✅ Salvato. Il servizio si sta riavviando.</p>";
                if (listener != null) listener.onSaved();
            } catch (IllegalArgumentException e) {
                msg = "<p class=err>❌ " + esc(e.getMessage()) + "</p>";
            }
        }
        respond(s.getOutputStream(), page(cfg, msg));
    }

    private static String page(Config cfg, String msg) {
        String tokenHint = cfg.token().isEmpty() ? "incolla il token di @BotFather"
            : "già impostato (…" + cfg.token().substring(Math.max(0, cfg.token().length() - 4)) + ") — lascia vuoto per non cambiarlo";
        return "<!doctype html><html lang=it><head><meta charset=utf-8>"
            + "<meta name=viewport content='width=device-width,initial-scale=1'><title>WoL Bridge</title>"
            + "<style>body{font-family:system-ui,sans-serif;background:#121826;color:#fff;max-width:520px;margin:0 auto;padding:16px}"
            + "label{display:block;margin-top:14px;color:#8a93a6;font-size:14px}"
            + "input{width:100%;box-sizing:border-box;padding:12px;font-size:16px;border-radius:8px;border:1px solid #33405e;background:#1e2a44;color:#fff}"
            + "button{margin-top:20px;width:100%;padding:14px;font-size:17px;border:0;border-radius:8px;background:#34c759;color:#000;font-weight:600}"
            + ".ok{color:#34c759}.err{color:#ff6b6b}code{background:#1e2a44;padding:2px 6px;border-radius:4px}</style></head><body>"
            + "<h1>WoL Bridge</h1>" + msg
            + "<form method=post>"
            + "<label>Token del bot Telegram</label><input name=token autocomplete=off placeholder='" + esc(tokenHint) + "'>"
            + "<label>MAC address del PC</label><input name=mac value='" + esc(cfg.mac()) + "' placeholder='AA:BB:CC:DD:EE:FF'>"
            + "<label>IP del PC (facoltativo)</label><input name=pc_ip value='" + esc(cfg.pcIp()) + "' placeholder='192.168.1.50'>"
            + "<label>Broadcast (facoltativo)</label><input name=broadcast value='" + esc(cfg.broadcast()) + "' placeholder='automatico'>"
            + "<button>Salva</button></form>"
            + "<p>Poi su Telegram invia al tuo bot: <code>/start " + cfg.pairCode() + "</code></p>"
            + "</body></html>";
    }

    private static void respond(OutputStream out, String html) throws Exception {
        byte[] b = html.getBytes("UTF-8");
        String head = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " + b.length
            + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n";
        out.write(head.getBytes("UTF-8"));
        out.write(b);
        out.flush();
    }

    private static String readLine(InputStream in) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') break;
            if (c != '\r') buf.write(c);
            if (buf.size() > 4096) break;
        }
        if (c == -1 && buf.size() == 0) return null;
        return buf.toString("UTF-8");
    }

    private static Map<String, String> parseForm(String body) throws Exception {
        Map<String, String> m = new HashMap<>();
        for (String kv : body.split("&")) {
            int eq = kv.indexOf('=');
            if (eq > 0) m.put(URLDecoder.decode(kv.substring(0, eq), "UTF-8"), URLDecoder.decode(kv.substring(eq + 1), "UTF-8"));
        }
        return m;
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;").replace("\"", "&quot;");
    }
}
