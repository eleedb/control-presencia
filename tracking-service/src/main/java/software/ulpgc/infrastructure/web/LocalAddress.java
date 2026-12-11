package software.ulpgc.infrastructure.web;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Finds this computer's IP on the local network so the phone can open the form. */
public final class LocalAddress {
    private LocalAddress() {}

    public static String detect() {
        try {
            List<String> candidates = Collections.list(NetworkInterface.getNetworkInterfaces()).stream()
                    .filter(LocalAddress::isUsable)
                    .flatMap(ni -> Collections.list(ni.getInetAddresses()).stream())
                    .filter(a -> a instanceof Inet4Address && a.isSiteLocalAddress())
                    .map(InetAddress::getHostAddress)
                    .sorted(Comparator.comparingInt(LocalAddress::priority))
                    .toList();
            return candidates.isEmpty() ? "localhost" : candidates.getFirst();
        } catch (SocketException e) {
            return "localhost";
        }
    }

    private static boolean isUsable(NetworkInterface ni) {
        try {
            String name = (ni.getDisplayName() + " " + ni.getName()).toLowerCase(Locale.ROOT);
            boolean virtual = name.contains("virtual") || name.contains("vethernet") || name.contains("vmware")
                    || name.contains("docker") || name.contains("wsl") || name.contains("hyper-v");
            return ni.isUp() && !ni.isLoopback() && !ni.isVirtual() && !virtual;
        } catch (SocketException e) {
            return false;
        }
    }

    private static int priority(String ip) {
        if (ip.startsWith("192.168.")) return 0;
        if (ip.startsWith("10.")) return 1;
        return 2;
    }
}
