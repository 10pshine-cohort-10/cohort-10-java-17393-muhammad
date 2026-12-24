package com.tenpearls.contactmanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.tenpearls.contactmanagement.config.JwtProperties;
import com.tenpearls.contactmanagement.dto.AuthResponse;
import com.tenpearls.contactmanagement.entity.User;

class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";
    private static final String OTHER_SECRET = "fedcba9876543210fedcba9876543210";

    private final JwtDecoder decoder = decoderFor(SECRET);
    private final JwtService jwtService =
            new JwtService(encoderFor(SECRET), new JwtProperties(SECRET, 60));

    @Test
    void buildAuthResponse_returnsBearerTokenWithConfiguredLifetime() {
        AuthResponse response = jwtService.buildAuthResponse(userWithId(42L));

        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(3600);
        assertThat(response.accessToken()).isNotBlank();
    }

    @Test
    void buildAuthResponse_tokenCarriesUserIdAsSubjectAndExpiresAfterOneHour() {
        AuthResponse response = jwtService.buildAuthResponse(userWithId(42L));

        Jwt jwt = decoder.decode(response.accessToken());

        assertThat(jwt.getSubject()).isEqualTo("42");
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("contact-management");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()).getSeconds()).isEqualTo(3600);
    }

    @Test
    void decoder_rejectsTokenSignedWithADifferentKey() {
        JwtService otherService = new JwtService(encoderFor(OTHER_SECRET), new JwtProperties(OTHER_SECRET, 60));
        String foreignToken = otherService.buildAuthResponse(userWithId(42L)).accessToken();

        assertThatThrownBy(() -> decoder.decode(foreignToken)).isInstanceOf(JwtException.class);
    }

    private static JwtEncoder encoderFor(String secret) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(keyFor(secret)));
    }

    private static JwtDecoder decoderFor(String secret) {
        return NimbusJwtDecoder.withSecretKey(keyFor(secret)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    private static SecretKey keyFor(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    private static User userWithId(Long id) {
        User user = new User("user@example.com", null, "hash");
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}