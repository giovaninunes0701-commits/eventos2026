package com.curso.eventos.api.dto;

import com.curso.eventos.domain.TipoEventoSeguranca;
import java.time.Instant;

public record EventoSegurancaResponse(
        Long id,
        TipoEventoSeguranca tipo,
        Instant ocorridoEm,
        Long atorContaId,
        Long alvoContaId,
        String enderecoOrigem
) {
}
