package org.institute.alumni.config;

import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.encoder.ByteMatrix;
import com.google.zxing.qrcode.encoder.Encoder;
import com.google.zxing.qrcode.encoder.QRCode;
import jakarta.servlet.http.HttpServletRequest;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Collections;
import java.util.Map;

/** QR codes drawn as one SVG path, and the address a phone can actually reach. */
public final class QrCodes {

    private QrCodes() { }

    /** A record of the code: its size in modules and an SVG path of the dark ones. */
    public record Qr(int size, String path) {
        public int getSize() { return size; }
        public String getPath() { return path; }
        public String getViewBox() { return "-2 -2 " + (size + 4) + " " + (size + 4); }
    }

    public static Qr svgPath(String text) {
        try {
            QRCode code = Encoder.encode(text, ErrorCorrectionLevel.M, Map.of(EncodeHintType.CHARACTER_SET, "UTF-8"));
            ByteMatrix m = code.getMatrix();
            StringBuilder d = new StringBuilder();
            for (int y = 0; y < m.getHeight(); y++) {
                int x = 0;
                while (x < m.getWidth()) {
                    if (m.get(x, y) == 1) {
                        int start = x;
                        while (x < m.getWidth() && m.get(x, y) == 1) { x++; }
                        d.append('M').append(start).append(' ').append(y).append('h').append(x - start).append("v1h-").append(x - start).append('z');
                    } else {
                        x++;
                    }
                }
            }
            return new Qr(m.getWidth(), d.toString());
        } catch (WriterException e) {
            return new Qr(1, "");
        }
    }

    /** The scheme, host and port a phone should use. A localhost address becomes this computer's local network address. */
    public static String reachableAddress(HttpServletRequest request) {
        String host = request.getServerName();
        int port = request.getServerPort();
        String scheme = request.getScheme();
        // Behind a hosting proxy the visitor's scheme arrives in a header; use it so the code says https.
        String forwarded = request.getHeader("X-Forwarded-Proto");
        if ("https".equals(forwarded) || "http".equals(forwarded)) {
            scheme = forwarded;
            port = "https".equals(forwarded) ? 443 : 80;
        }
        if ("localhost".equalsIgnoreCase(host) || host.startsWith("127.") || "[::1]".equals(host) || "0:0:0:0:0:0:0:1".equals(host)) {
            String lan = lanAddress();
            if (lan != null) {
                host = lan;
            }
        }
        boolean plainPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        return scheme + "://" + host + (plainPort ? "" : ":" + port);
    }

    private static String lanAddress() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!n.isUp() || n.isLoopback() || n.isVirtual()) { continue; }
                String name = (n.getDisplayName() + " " + n.getName()).toLowerCase();
                if (name.contains("virtual") || name.contains("vmware") || name.contains("vbox") || name.contains("hyper-v") || name.contains("wsl") || name.contains("docker")) { continue; }
                for (InetAddress a : Collections.list(n.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) {
                        return a.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
            // No network address: the code keeps the address the page was opened with.
        }
        return null;
    }
}
