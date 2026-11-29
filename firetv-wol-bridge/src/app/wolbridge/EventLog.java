package app.wolbridge;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

/** Piccolo registro in memoria mostrato sullo schermo dell'app. */
final class EventLog {
    private static final int MAX = 14;
    private static final ArrayDeque<String> lines = new ArrayDeque<>();
    static volatile String serviceState = "Servizio fermo";

    static synchronized void add(String msg) {
        String t = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.ITALY).format(new Date());
        lines.addFirst(t + "  " + msg);
        while (lines.size() > MAX) lines.removeLast();
        android.util.Log.i("WolBridge", msg);
    }

    static synchronized String dump() {
        StringBuilder sb = new StringBuilder();
        Iterator<String> it = lines.iterator();
        while (it.hasNext()) sb.append(it.next()).append('\n');
        return sb.length() == 0 ? "(nessun evento)" : sb.toString();
    }
}
