package com.curso.eventos.application;

import java.time.Instant;

public record TokensAutenticacao(
        TokenAcesso accessToken,
        String refreshToken,
        Instant refreshTokenExpiresAt
) {
}
