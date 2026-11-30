package vn.edu.ptit.npoj.application.attempt;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.stereotype.Component;

@Component
public class RuntimeQCodeHasher {

    public String hash(String qCode) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(qCode.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
