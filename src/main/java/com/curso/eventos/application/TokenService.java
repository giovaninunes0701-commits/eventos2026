package com.curso.eventos.application;

import com.curso.eventos.config.JwtProperties;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final JwtProperties properties;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, JwtProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    public TokenAcesso emitir(Authentication authentication) {
        return emitir(authentication, null);
    }

    public TokenAcesso emitir(Authentication authentication, String sessaoId) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("Autenticacao obrigatoria");
        }

        Instant agora = clock.instant();
        Instant expiraEm = agora.plus(properties.expiration());

        List<String> perfis = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(valor -> valor.startsWith("ROLE_"))
                .map(valor -> valor.substring(5))
                .sorted()
                .toList();

        var builder = JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .issuedAt(agora)
                .expiresAt(expiraEm)
                .subject(authentication.getName())
                .id(UUID.randomUUID().toString())
                .claim("perfis", perfis);

        if (sessaoId != null) {
            builder.claim("sid", sessaoId);
        }

        String jwt = encoder.encode(
                JwtEncoderParameters.from(builder.build())
        ).getTokenValue();

        return new TokenAcesso(
                jwt,
                expiraEm,
                properties.expiration().toSeconds()
        );
    }
}
