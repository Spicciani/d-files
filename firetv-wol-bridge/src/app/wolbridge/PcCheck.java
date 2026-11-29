package app.wolbridge;

import java.net.ConnectException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Verifica (best effort) se il PC è acceso. */
final class PcCheck {
    // SMB, RDP, NetBIOS, RPC, SSH: basta che una risponda (anche con "rifiutato").
    private static final int[] PORTS = {445, 3389, 139, 135, 22};

    private PcCheck() { }

    static boolean isOnline(String ip) {
        if (ip == null || ip.isEmpty()) return false;
        for (int port : PORTS) {
            Socket s = new Socket();
            try {
                s.connect(new InetSocketAddress(ip, port), 700);
                return true;
            } catch (ConnectException e) {
                // "Connection refused" = la macchina ha risposto con un RST: è accesa.
                // "Host/Network unreachable" invece significa che non risponde.
                String m = String.valueOf(e.getMessage()).toLowerCase();
                if (m.contains("refused")) return true;
            } catch (Exception ignored) {
                // timeout: proviamo la prossima porta
            } finally {
                try { s.close(); } catch (Exception ignored) { }
            }
        }
        try {
            return InetAddress.getByName(ip).isReachable(1500);
        } catch (Exception e) {
            return false;
        }
    }
}
