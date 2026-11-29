package app.wolbridge;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Map;

/** Client minimale per la Bot API di Telegram (solo connessioni in uscita, nessuna porta aperta). */
final class Telegram {
    private final String token;
    private volatile HttpURLConnection current;

    Telegram(String token) { this.token = token; }

    JSONObject call(String method, Map<String, String> params, int readTimeoutMs) throws Exception {
        StringBuilder body = new StringBuilder();
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (body.length() > 0) body.append('&');
            body.append(URLEncoder.encode(e.getKey(), "UTF-8")).append('=')
                .append(URLEncoder.encode(e.getValue(), "UTF-8"));
        }
        byte[] out = body.toString().getBytes("UTF-8");

        HttpURLConnection c = (HttpURLConnection) new URL("https://api.telegram.org/bot" + token + "/" + method).openConnection();
        current = c;
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(readTimeoutMs);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
            OutputStream os = c.getOutputStream();
            os.write(out);
            os.close();

            int code = c.getResponseCode();
            InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            if (is != null) {
                byte[] b = new byte[8192];
                int n;
                while ((n = is.read(b)) > 0) buf.write(b, 0, n);
                is.close();
            }
            JSONObject json = new JSONObject(buf.toString("UTF-8"));
            if (!json.optBoolean("ok")) {
                throw new TelegramException(code, json.optString("description", "errore " + code));
            }
            return json;
        } finally {
            current = null;
            c.disconnect();
        }
    }

    /** Interrompe una richiesta in corso (usato quando il servizio si ferma). */
    void abort() {
        HttpURLConnection c = current;
        if (c != null) c.disconnect();
    }

    void send(long chatId, String text, String replyMarkup) {
        Map<String, String> p = new LinkedHashMap<>();
        p.put("chat_id", String.valueOf(chatId));
        p.put("text", text);
        if (replyMarkup != null) p.put("reply_markup", replyMarkup);
        try {
            call("sendMessage", p, 20000);
        } catch (Exception e) {
            EventLog.add("Invio messaggio fallito: " + e.getMessage());
        }
    }

    static final class TelegramException extends Exception {
        final int code;
        TelegramException(int code, String msg) { super(msg); this.code = code; }
    }
}
