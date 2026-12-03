package com.zambacare.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Codificador de contraseñas para ZambaCare.
 *
 * <p>Las cuentas nuevas se guardan con BCrypt. Las cuentas antiguas, creadas con
 * SHA-256 + salt, se siguen pudiendo validar con el formato
 * {@code sha256$<salt>$<hash>} para no perder accesos ya registrados.</p>
 */
public class LegacyPasswordEncoder implements PasswordEncoder {
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

    @Override
    public String encode(CharSequence rawPassword) {
        return bcrypt.encode(rawPassword);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String encodedPassword) {
        if (encodedPassword == null || rawPassword == null) return false;
        if (encodedPassword.startsWith("sha256$")) {
            return matchesLegacy(rawPassword, encodedPassword);
        }
        return bcrypt.matches(rawPassword, encodedPassword);
    }

    @Override
    public boolean upgradeEncoding(String encodedPassword) {
        return encodedPassword != null && encodedPassword.startsWith("sha256$");
    }

    private boolean matchesLegacy(CharSequence rawPassword, String encodedPassword) {
        String[] parts = encodedPassword.split("\\$", 3);
        if (parts.length != 3) return false;
        try {
            byte[] salt = HexFormat.of().parseHex(parts[1]);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt);
            byte[] actual = digest.digest(rawPassword.toString().getBytes(StandardCharsets.UTF_8));
            byte[] expected = HexFormat.of().parseHex(parts[2]);
            return MessageDigest.isEqual(actual, expected);
        } catch (IllegalArgumentException | NoSuchAlgorithmException exception) {
            return false;
        }
    }
}
