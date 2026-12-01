package com.curso.eventos.repository;

import com.curso.eventos.domain.EventoSeguranca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.curso.eventos.domain.TipoEventoSeguranca;

public interface EventoSegurancaRepository
        extends JpaRepository<EventoSeguranca, Long> {

    Page<EventoSeguranca> findByTipo(
            TipoEventoSeguranca tipo,
            Pageable pageable
    );

}
