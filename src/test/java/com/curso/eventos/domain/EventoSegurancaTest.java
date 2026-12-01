package com.curso.eventos.domain;

import org.junit.jupiter.api.Test;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class EventoSegurancaTest {

    @Test
    void deveCriarEventoSemSegredos() {
        EventoSeguranca evento = new EventoSeguranca(
                TipoEventoSeguranca.LOGIN_FALHA,
                Instant.parse("2026-12-01T12:00:00Z"),
                null,
                null,
                "a".repeat(64),
                "127.0.0.1"
        );

        assertEquals(TipoEventoSeguranca.LOGIN_FALHA, evento.getTipo());
        assertEquals("127.0.0.1", evento.getEnderecoOrigem());
        assertNull(evento.getAtorContaId());
    }

    @Test
    void deveRejeitarInjecaoDeQuebraDeLinha() {
        assertThrows(IllegalArgumentException.class,
                () -> new EventoSeguranca(
                        TipoEventoSeguranca.LOGIN_FALHA,
                        Instant.now(),
                        null,
                        null,
                        "a".repeat(64),
                        "127.0.0.1\nLOGIN_SUCESSO"
                ));
    }

    @Test
    void deveRejeitarIdentificadorInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new EventoSeguranca(
                        TipoEventoSeguranca.LOGIN_FALHA,
                        Instant.now(),
                        null,
                        null,
                        "login.original",
                        "127.0.0.1"
                ));
    }
}
