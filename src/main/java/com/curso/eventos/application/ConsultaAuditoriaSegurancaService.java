package com.curso.eventos.application;

import com.curso.eventos.api.dto.EventoSegurancaResponse;
import com.curso.eventos.domain.EventoSeguranca;
import com.curso.eventos.domain.TipoEventoSeguranca;
import com.curso.eventos.repository.EventoSegurancaRepository;

import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaAuditoriaSegurancaService {

    private final EventoSegurancaRepository repository;

    public ConsultaAuditoriaSegurancaService(
            EventoSegurancaRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public Page<EventoSegurancaResponse> consultar(
            TipoEventoSeguranca tipo,
            int pagina,
            int tamanho) {

        if (pagina < 0 || tamanho < 1 || tamanho > 100) {
            throw new IllegalArgumentException(
                    "Paginacao invalida");
        }

        Pageable paginacao = PageRequest.of(
                pagina,
                tamanho,
                Sort.by(
                    Sort.Order.desc("ocorridoEm"),
                    Sort.Order.desc("id")
                )
        );

        Page<EventoSeguranca> resultado;

        if (tipo == null) {
            resultado = repository.findAll(paginacao);
        } else {
            resultado = repository.findByTipo(tipo, paginacao);
        }

        return resultado.map(evento ->
                new EventoSegurancaResponse(
                        evento.getId(),
                        evento.getTipo(),
                        evento.getOcorridoEm(),
                        evento.getAtorContaId(),
                        evento.getAlvoContaId(),
                        evento.getEnderecoOrigem()
                )
        );
    }
}
