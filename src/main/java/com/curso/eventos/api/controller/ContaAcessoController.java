
package com.curso.eventos.api.controller;

import com.curso.eventos.api.dto.AlterarSenhaRequest;
import com.curso.eventos.api.dto.ContaAcessoRequest;
import com.curso.eventos.api.dto.ContaAcessoResponse;
import com.curso.eventos.api.dto.PerfisContaAcessoRequest;
import com.curso.eventos.api.dto.StatusContaAcessoRequest;
import com.curso.eventos.application.ContaAcessoService;
import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.StatusContaAcesso;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contas-acesso")
public class ContaAcessoController {

    private final ContaAcessoService service;

    public ContaAcessoController(ContaAcessoService service) {
        this.service = service;
    }

    @Operation(
            summary = "Cadastrar conta de acesso",
            description = "Exige perfil ADMINISTRADOR"
    )
    @PostMapping
    public ResponseEntity<ContaAcessoResponse> cadastrar(
            @Valid @RequestBody ContaAcessoRequest request) {

        ContaAcesso conta = service.cadastrar(
                request.pessoaId(),
                request.login(),
                request.senha()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paraResponse(conta));
    }

    @Operation(summary = "Consultar minha conta autenticada")
    @GetMapping("/me")
    public ContaAcessoResponse minhaConta(Authentication authentication) {
        ContaAcesso conta = service.buscarPorLogin(authentication.getName());
        return paraResponse(conta);
    }

    @Operation(summary = "Alterar minha senha")
    @PutMapping("/me/senha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void alterarMinhaSenha(
            Authentication authentication,
            @Valid @RequestBody AlterarSenhaRequest request) {

        ContaAcesso conta = service.buscarPorLogin(authentication.getName());

        service.alterarSenha(
                conta.getId(),
                request.senhaAtual(),
                request.novaSenha()
        );
    }

    // Aula 14 - Alterar os perfis de uma conta
    @Operation(
            summary = "Alterar perfis de uma conta",
            description = "Exige perfil ADMINISTRADOR"
    )
    @PutMapping("/{id}/perfis")
    public ContaAcessoResponse alterarPerfis(
            @PathVariable Long id,
            @Valid @RequestBody PerfisContaAcessoRequest request) {

        ContaAcesso conta = service.alterarPerfis(
                id,
                request.perfis()
        );

        return paraResponse(conta);
    }

    // Aula 14 - Ativar ou bloquear uma conta
    @Operation(
            summary = "Alterar status de uma conta",
            description = "Exige perfil ADMINISTRADOR"
    )
    @PutMapping("/{id}/status")
    public ContaAcessoResponse alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusContaAcessoRequest request) {

        ContaAcesso conta;

        if (request.status() == StatusContaAcesso.ATIVA) {
            conta = service.ativar(id);
        } else if (request.status() == StatusContaAcesso.BLOQUEADA) {
            conta = service.bloquear(id);
        } else {
            throw new IllegalArgumentException("Status invalido");
        }

        return paraResponse(conta);
    }

    private ContaAcessoResponse paraResponse(ContaAcesso conta) {
        return new ContaAcessoResponse(
                conta.getId(),
                conta.getPessoa().getId(),
                conta.getPessoa().getNome(),
                conta.getLogin(),
                conta.getStatus(),
                conta.getPerfis()
        );
    }
}
