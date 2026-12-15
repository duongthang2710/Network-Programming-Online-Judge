package vn.edu.ptit.npoj.security;

import java.util.List;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletRequestWrapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import vn.edu.ptit.npoj.config.LoginMonitorProperties;

final class LoginClientInfo {
    private final List<IpAddressMatcher> proxies;
    LoginClientInfo(LoginMonitorProperties properties) { proxies = properties.trustedProxyCidrs().stream().map(IpAddressMatcher::new).toList(); }
    String ip(HttpServletRequest request) {
        ServletRequest raw = request;
        while (raw instanceof ServletRequestWrapper wrapper) raw = wrapper.getRequest();
        String remote = clean(raw.getRemoteAddr(), 64);
        // X-Real-IP must be overwritten by our Caddy. Never trust a client-provided Forwarded/XFF header.
        if (literalIp(remote) && raw instanceof HttpServletRequest http && proxies.stream().anyMatch(proxy -> proxy.matches(remote))) {
            String forwarded = clean(http.getHeader("X-Real-IP"), 64);
            if (literalIp(forwarded)) return forwarded;
        }
        return remote;
    }
    private boolean literalIp(String value) {
        if (value.matches("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}"))
            return java.util.Arrays.stream(value.split("\\.")).allMatch(part -> Integer.parseInt(part) <= 255);
        if (value.contains(":") && value.matches("[0-9a-fA-F:]{2,64}")) {
            try { return java.net.InetAddress.getByName(value) instanceof java.net.Inet6Address; }
            catch (java.net.UnknownHostException ignored) { return false; }
        }
        return false;
    }
    static String clean(String value, int max) {
        if (value == null) return "";
        return value.replaceAll("[\\p{Cntrl}]", " ").substring(0, Math.min(value.length(), max));
    }
    static String label(String ua) {
        String browser = ua.contains("Edg/") ? "Edge" : ua.contains("OPR/") ? "Opera" : ua.contains("Firefox/") ? "Firefox"
                : ua.contains("Chrome/") ? "Chrome" : ua.contains("Safari/") ? "Safari" : "Trình duyệt/ứng dụng khác";
        String os = ua.contains("Android") ? "Android" : ua.contains("iPhone") || ua.contains("iPad") ? "iOS"
                : ua.contains("Windows") ? "Windows" : ua.contains("Macintosh") ? "macOS" : ua.contains("Linux") ? "Linux" : "HĐH chưa rõ";
        return ua.isBlank() ? "Chưa ghi nhận User-Agent" : browser + " · " + os;
    }
}
