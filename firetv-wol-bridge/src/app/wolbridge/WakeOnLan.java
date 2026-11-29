package app.wolbridge;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Costruisce e invia il "magic packet" del Wake-on-LAN. */
final class WakeOnLan {
    private WakeOnLan() { }

    static byte[] parseMac(String mac) {
        String hex = mac.replaceAll("[^0-9A-Fa-f]", "");
        if (hex.length() != 12) throw new IllegalArgumentException("MAC non valido: " + mac);
        byte[] b = new byte[6];
        for (int i = 0; i < 6; i++) b[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        return b;
    }

    static byte[] magicPacket(byte[] mac) {
        byte[] p = new byte[6 + 16 * 6];
        for (int i = 0; i < 6; i++) p[i] = (byte) 0xFF;
        for (int i = 6; i < p.length; i += 6) System.arraycopy(mac, 0, p, i, 6);
        return p;
    }

    /** Indirizzi broadcast IPv4 delle interfacce attive (Wi-Fi/Ethernet) + 255.255.255.255. */
    static List<InetAddress> broadcastTargets(String override) throws Exception {
        Set<InetAddress> out = new LinkedHashSet<>();
        if (override != null && !override.isEmpty()) {
            out.add(InetAddress.getByName(override));
        }
        for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!ni.isUp() || ni.isLoopback()) continue;
            for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                if (ia.getAddress() instanceof Inet4Address && ia.getBroadcast() != null) {
                    out.add(ia.getBroadcast());
                }
            }
        }
        out.add(InetAddress.getByName("255.255.255.255"));
        return new ArrayList<>(out);
    }

    /** Invia il pacchetto più volte su porte 9 e 7 a tutti i broadcast. Ritorna le destinazioni usate. */
    static List<InetAddress> send(String mac, String broadcastOverride) throws Exception {
        byte[] data = magicPacket(parseMac(mac));
        List<InetAddress> targets = broadcastTargets(broadcastOverride);
        DatagramSocket s = new DatagramSocket();
        try {
            s.setBroadcast(true);
            for (int round = 0; round < 3; round++) {
                for (InetAddress t : targets) {
                    s.send(new DatagramPacket(data, data.length, t, 9));
                    s.send(new DatagramPacket(data, data.length, t, 7));
                }
                Thread.sleep(150);
            }
        } finally {
            s.close();
        }
        return targets;
    }

    /** IPv4 locale del Fire TV, per mostrare l'indirizzo della pagina di configurazione. */
    static String localIp() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (InterfaceAddress ia : ni.getInterfaceAddresses()) {
                    if (ia.getAddress() instanceof Inet4Address) return ia.getAddress().getHostAddress();
                }
            }
        } catch (Exception ignored) { }
        return null;
    }
}
