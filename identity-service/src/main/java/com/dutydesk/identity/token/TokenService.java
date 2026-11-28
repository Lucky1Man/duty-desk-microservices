package com.dutydesk.identity.token;

import com.dutydesk.identity.account.Account;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;

/**
 * Issues RS256 access tokens. Only this service holds the private key; the other services verify tokens with
 * the public key and read the caller from the claims: sub = participant id, email, name, role.
 */
@Service
public class TokenService {

    /** A signed token and the moment it stops being valid. */
    public record IssuedToken(String value, Instant expiresAt) {
    }

    private final JwtEncoder encoder;
    private final String issuer;
    private final Duration timeToLive;

    public TokenService(@Value("${jwt.private-key-location}") Resource privateKey,
                        @Value("${spring.security.oauth2.resourceserver.jwt.public-key-location}") Resource publicKey,
                        @Value("${jwt.issuer}") String issuer,
                        @Value("${jwt.time-to-live}") Duration timeToLive) throws IOException {
        RSAKey key = new RSAKey.Builder(readPublicKey(publicKey)).privateKey(readPrivateKey(privateKey)).build();
        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        this.issuer = issuer;
        this.timeToLive = timeToLive;
    }

    public IssuedToken issue(Account account) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(timeToLive);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(account.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("email", account.getEmail())
                .claim("name", account.getFullName())
                .claim("role", account.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, expiresAt);
    }

    private static RSAPrivateKey readPrivateKey(Resource resource) throws IOException {
        try (InputStream in = resource.getInputStream()) {
            return RsaKeyConverters.pkcs8().convert(in);
        }
    }

    private static RSAPublicKey readPublicKey(Resource resource) throws IOException {
        try (InputStream in = resource.getInputStream()) {
            return RsaKeyConverters.x509().convert(in);
        }
    }
}
