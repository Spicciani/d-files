package app.wolbridge;

import android.content.Context;
import android.content.SharedPreferences;

import java.security.SecureRandom;
import java.util.LinkedHashSet;
import java.util.Set;

/** Impostazioni salvate sul Fire TV. */
final class Config {
    private static final String FILE = "wolbridge";
    private final SharedPreferences p;

    Config(Context c) {
        p = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    String token() { return p.getString("token", "").trim(); }
    String mac() { return p.getString("mac", "").trim(); }
    String pcIp() { return p.getString("pc_ip", "").trim(); }
    String broadcast() { return p.getString("broadcast", "").trim(); }
    long offset() { return p.getLong("offset", 0); }

    boolean isConfigured() { return !token().isEmpty() && !mac().isEmpty(); }

    /** Salva i campi. Se il token cambia, azzera offset e utenti abbinati (è un altro bot). */
    void save(String token, String mac, String pcIp, String broadcast) {
        SharedPreferences.Editor e = p.edit();
        if (token != null && !token.trim().isEmpty() && !token.trim().equals(token())) {
            e.putString("token", token.trim());
            e.putLong("offset", 0);
            e.putString("chats", "");
        }
        if (mac != null) e.putString("mac", mac.trim().toUpperCase());
        if (pcIp != null) e.putString("pc_ip", pcIp.trim());
        if (broadcast != null) e.putString("broadcast", broadcast.trim());
        e.apply();
    }

    void setOffset(long offset) { p.edit().putLong("offset", offset).apply(); }

    Set<Long> chats() {
        Set<Long> out = new LinkedHashSet<>();
        for (String s : p.getString("chats", "").split(",")) {
            if (!s.trim().isEmpty()) {
                try { out.add(Long.parseLong(s.trim())); } catch (NumberFormatException ignored) { }
            }
        }
        return out;
    }

    void addChat(long id) {
        Set<Long> c = chats();
        c.add(id);
        StringBuilder sb = new StringBuilder();
        for (Long l : c) { if (sb.length() > 0) sb.append(','); sb.append(l); }
        p.edit().putString("chats", sb.toString()).apply();
    }

    void clearChats() { p.edit().putString("chats", "").apply(); }

    /** Codice a 6 cifre mostrato sul TV: chi lo invia al bot con /start viene autorizzato. */
    String pairCode() {
        String code = p.getString("pair_code", "");
        if (code.isEmpty()) code = newPairCode();
        return code;
    }

    String newPairCode() {
        String code = String.format("%06d", new SecureRandom().nextInt(1000000));
        p.edit().putString("pair_code", code).apply();
        return code;
    }
}
