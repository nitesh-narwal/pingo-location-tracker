package me.niteshh.locationtracker.shared.security;

import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Supplies the RS256 key pair used to sign/verify access tokens (Section 7).
 * In prod, PEM-encoded keys are injected via JWT_PRIVATE_KEY / JWT_PUBLIC_KEY
 * env vars (never committed). If unset (local dev), an ephemeral key pair is
 * generated at startup -- fine for a single dev instance, but tokens won't
 * validate across a restart or a second instance, so this must never happen
 * in staging/prod.
 */
@Configuration
public class RsaKeyConfig {

    private static final Logger log = LoggerFactory.getLogger(RsaKeyConfig.class);

    @Bean
    public KeyPair jwtSigningKeyPair(PingoProperties properties) {
        String privatePem = properties.getJwt().getPrivateKey();
        String publicPem = properties.getJwt().getPublicKey();

        if (privatePem == null || privatePem.isBlank() || publicPem == null || publicPem.isBlank()) {
            log.warn("JWT_PRIVATE_KEY/JWT_PUBLIC_KEY not set -- generating an EPHEMERAL RSA key pair. "
                    + "Access tokens will stop validating on restart. Do not run like this in staging/prod.");
            return generateEphemeralKeyPair();
        }

        try {
            KeyFactory kf = KeyFactory.getInstance("RSA");
            PrivateKey privateKey = kf.generatePrivate(new PKCS8EncodedKeySpec(decode(privatePem)));
            PublicKey publicKey = kf.generatePublic(new X509EncodedKeySpec(decode(publicPem)));
            return new KeyPair(publicKey, privateKey);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load configured JWT RSA key pair", e);
        }
    }

    private byte[] decode(String pem) {
        String cleaned = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replaceAll("\\s", "");
        return Base64.getDecoder().decode(cleaned);
    }

    private KeyPair generateEphemeralKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA algorithm unavailable", e);
        }
    }
}
