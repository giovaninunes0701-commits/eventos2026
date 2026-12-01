package com.curso.eventos.api.controller;

import com.curso.eventos.api.dto.EventoSegurancaResponse;
import com.curso.eventos.application.ConsultaAuditoriaSegurancaService;
import com.curso.eventos.domain.TipoEventoSeguranca;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auditoria-seguranca")
public class AuditoriaSegurancaController {

    private final ConsultaAuditoriaSegurancaService service;

    public AuditoriaSegurancaController(
            ConsultaAuditoriaSegurancaService service) {
        this.service = service;
    }

    @Operation(
            summary = "Consultar eventos de seguranca",
            description = "Acesso exclusivo para ADMINISTRADOR"
    )
    @GetMapping
    public Page<EventoSegurancaResponse> consultar(
            @RequestParam(required = false)
            TipoEventoSeguranca tipo,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return service.consultar(tipo, page, size);
    }
}
