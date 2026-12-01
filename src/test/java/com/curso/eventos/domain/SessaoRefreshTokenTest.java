package com.curso.eventos.domain;

import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SessaoRefreshTokenTest {

    private static final Instant INICIO =
            Instant.parse("2026-10-29T12:00:00Z");

    private SessaoRefreshToken novaSessao() {
        return new SessaoRefreshToken(
                mock(ContaAcesso.class),
                "11111111-1111-1111-1111-111111111111",
                "a".repeat(64),
                INICIO,
                INICIO.plus(Duration.ofHours(8))
        );
    }

    @Test
    void deveExpirarNoLimiteDeInatividade() {
        SessaoRefreshToken sessao = novaSessao();

        assertFalse(sessao.expirouPorInatividade(
                INICIO.plus(Duration.ofMinutes(29)),
                Duration.ofMinutes(30)));

        assertTrue(sessao.expirouPorInatividade(
                INICIO.plus(Duration.ofMinutes(30)),
                Duration.ofMinutes(30)));
    }

    @Test
    void deveRespeitarExpiracaoAbsoluta() {
        SessaoRefreshToken sessao = novaSessao();

        assertFalse(sessao.expirouAbsolutamente(
                INICIO.plus(Duration.ofHours(7))));

        assertTrue(sessao.expirouAbsolutamente(
                INICIO.plus(Duration.ofHours(8))));
    }

    @Test
    void deveMarcarTokenComoUtilizado() {
        SessaoRefreshToken sessao = novaSessao();

        sessao.marcarUtilizada(INICIO.plusSeconds(60));

        assertTrue(sessao.foiUtilizada());
        assertThrows(IllegalStateException.class,
                () -> sessao.marcarUtilizada(INICIO.plusSeconds(120)));
    }

    @Test
    void deveRevogarSessao() {
        SessaoRefreshToken sessao = novaSessao();

        sessao.revogar(
                INICIO.plusSeconds(30),
                MotivoRevogacaoRefreshToken.LOGOUT
        );

        assertTrue(sessao.estaRevogada());
        assertEquals(
                MotivoRevogacaoRefreshToken.LOGOUT,
                sessao.getMotivoRevogacao()
        );
    }

    @Test
    void deveImpedirExpiracaoInvalida() {
        assertThrows(IllegalArgumentException.class,
                () -> new SessaoRefreshToken(
                        mock(ContaAcesso.class),
                        "familia",
                        "b".repeat(64),
                        INICIO,
                        INICIO
                ));
    }
}
