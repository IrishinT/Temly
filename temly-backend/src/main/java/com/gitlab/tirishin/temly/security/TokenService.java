package com.gitlab.tirishin.temly.security;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.security.crypto.codec.Hex;
import org.springframework.security.crypto.keygen.BytesKeyGenerator;
import org.springframework.security.crypto.keygen.KeyGenerators;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

    private final BytesKeyGenerator secureKeyGenerator = KeyGenerators.secureRandom(32);

    public record TokenPair(String rawToken, String tokenHash) {}

    /**
     * Генерирует случайный токен высокой энтропии и возвращает пару:
     * - сырой токен
     * - его SHA-256 хеш.
     */
    public TokenPair generateTokenPair() {
        byte[] randomBytes = secureKeyGenerator.generateKey();
        String rawToken = new String(Hex.encode(randomBytes));
        String tokenHash = hashToken(rawToken);
        return new TokenPair(rawToken, tokenHash);
    }

    // TODO: Рассмотреть использование стандартных MessageDigest и HexFormat
    //  и проверить необходимость зависимости от Apache Commons Codec.
    /**
     * Вычисляет SHA-256 хеш от сырого токена.
     */
    public String hashToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Token cannot be null or blank");
        }
        return DigestUtils.sha256Hex(rawToken.trim());
    }
}