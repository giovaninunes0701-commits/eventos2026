package com.curso.eventos.domain;

import org.junit.jupiter.api.Test;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ProtecaoAutenticacaoTest {

    private static final Instant INICIO =
            Instant.parse("2026-12-01T12:00:00Z");

    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final Duration BLOQUEIO = Duration.ofMinutes(15);

    private ProtecaoAutenticacao novaProtecao() {
        return new ProtecaoAutenticacao("a".repeat(64));
    }

    @Test
    void deveBloquearNaQuintaFalha() {
        var protecao = novaProtecao();

        for (int i = 0; i < 4; i++) {
            assertFalse(protecao.registrarFalha(
                    INICIO, 5, JANELA, BLOQUEIO));
        }

        assertTrue(protecao.registrarFalha(
                INICIO, 5, JANELA, BLOQUEIO));

        assertEquals(5, protecao.getFalhasConsecutivas());
        assertTrue(protecao.estaBloqueada(INICIO.plusSeconds(1)));
    }

    @Test
    void deveLiberarNoFimDoBloqueio() {
        var protecao = novaProtecao();

        for (int i = 0; i < 5; i++) {
            protecao.registrarFalha(INICIO, 5, JANELA, BLOQUEIO);
        }

        assertTrue(protecao.estaBloqueada(
                INICIO.plus(JANELA).minusMillis(1)));

        assertFalse(protecao.estaBloqueada(
                INICIO.plus(JANELA)));
    }

    @Test
    void deveReiniciarContagemForaDaJanela() {
        var protecao = novaProtecao();

        for (int i = 0; i < 4; i++) {
            protecao.registrarFalha(INICIO, 5, JANELA, BLOQUEIO);
        }

        assertFalse(protecao.registrarFalha(
                INICIO.plus(JANELA), 5, JANELA, BLOQUEIO));

        assertEquals(1, protecao.getFalhasConsecutivas());
    }

    @Test
    void sucessoDeveLimparFalhas() {
        var protecao = novaProtecao();

        protecao.registrarFalha(INICIO, 5, JANELA, BLOQUEIO);
        protecao.registrarSucesso();

        assertEquals(0, protecao.getFalhasConsecutivas());
        assertNull(protecao.getBloqueadaAte());
        assertNull(protecao.getJanelaIniciadaEm());
    }

    @Test
    void deveRejeitarHashInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new ProtecaoAutenticacao("login.em.texto"));
    }
}
