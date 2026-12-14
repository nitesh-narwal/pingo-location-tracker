package me.niteshh.pingo;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Which server addresses the app accepts. Plain http only ever goes to a machine on a private network. */
final class Net {

    private Net() { }

    /** The address as scheme://host[:port], or null with the reason in {@code error[0]}. */
    static String normalize(String input, String[] error) {
        String text = input == null ? "" : input.trim();
        if (text.isEmpty()) {
            error[0] = "Type the address of your Pingo server.";
            return null;
        }
        if (!text.contains("://")) {
            String host = hostOf("x://" + text);
            text = (host != null && isPrivateHost(host) ? "http://" : "https://") + text;
        }
        URI uri;
        try {
            uri = new URI(text);
        } catch (URISyntaxException e) {
            error[0] = "That does not look like an address.";
            return null;
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        String host = uri.getHost();
        if ((!scheme.equals("http") && !scheme.equals("https")) || host == null || host.isEmpty()) {
            error[0] = "Use an address that starts with https:// or http://.";
            return null;
        }
        if (scheme.equals("http") && !isPrivateHost(host)) {
            error[0] = "Plain http is only allowed for a server on your own network. Use https:// for this one.";
            return null;
        }
        String origin = scheme + "://" + host.toLowerCase(Locale.ROOT);
        if (uri.getPort() != -1) origin += ":" + uri.getPort();
        return origin;
    }

    private static String hostOf(String text) {
        try {
            return new URI(text).getHost();
        } catch (URISyntaxException e) {
            return null;
        }
    }

    /** Loopback, link-local, RFC 1918 and unique-local addresses, plus names that cannot exist on the internet. */
    static boolean isPrivateHost(String rawHost) {
        String host = rawHost.toLowerCase(Locale.ROOT);
        if (host.startsWith("[") && host.endsWith("]")) host = host.substring(1, host.length() - 1);
        if (host.equals("localhost") || host.endsWith(".localhost") || host.endsWith(".local")
                || host.endsWith(".lan") || host.endsWith(".home") || host.endsWith(".internal")) {
            return true;
        }
        if (host.indexOf(':') >= 0) { // IPv6
            return host.equals("::1") || host.startsWith("fe8") || host.startsWith("fe9") || host.startsWith("fea")
                    || host.startsWith("feb") || host.startsWith("fc") || host.startsWith("fd");
        }
        String[] parts = host.split("\\.");
        if (parts.length == 4) {
            int[] n = new int[4];
            for (int i = 0; i < 4; i++) {
                try {
                    n[i] = Integer.parseInt(parts[i]);
                } catch (NumberFormatException e) {
                    return false; // a name like 10.example.com
                }
                if (n[i] < 0 || n[i] > 255) return false;
            }
            return n[0] == 127 || n[0] == 10 || (n[0] == 172 && n[1] >= 16 && n[1] <= 31)
                    || (n[0] == 192 && n[1] == 168) || (n[0] == 169 && n[1] == 254);
        }
        return !host.contains("."); // a single-label name such as "pingo-server"
    }
}
