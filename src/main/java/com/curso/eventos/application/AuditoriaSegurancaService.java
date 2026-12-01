package com.curso.eventos.application;

import com.curso.eventos.domain.*;
import com.curso.eventos.repository.EventoSegurancaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;

@Service
public class AuditoriaSegurancaService {

    private final EventoSegurancaRepository eventos;
    private final Clock clock;

    public AuditoriaSegurancaService(
            EventoSegurancaRepository eventos,
            Clock clock) {
        this.eventos = eventos;
        this.clock = clock;
    }

    @Transactional
    public void registrar(
            TipoEventoSeguranca tipo,
            Long atorId,
            Long alvoId,
            String identificadorHash,
            String origem) {

        eventos.save(new EventoSeguranca(
                tipo,
                clock.instant(),
                atorId,
                alvoId,
                identificadorHash,
                origem
        ));
    }
}
