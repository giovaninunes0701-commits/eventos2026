package com.curso.eventos.api.controller;

import com.curso.eventos.api.dto.*;
import com.curso.eventos.application.*;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/autenticacao")
public class AutenticacaoController {

    private final AutenticacaoService autenticacao;
    private final SessaoAutenticacaoService sessoes;

    public AutenticacaoController(
            AutenticacaoService autenticacao,
            SessaoAutenticacaoService sessoes) {
        this.autenticacao = autenticacao;
        this.sessoes = sessoes;
    }

    @Operation(summary = "Autenticar e emitir access e refresh tokens")
    @PostMapping("/login")
    public TokenResponse login(
            @Valid @RequestBody LoginRequest request,
            jakarta.servlet.http.HttpServletRequest httpRequest) {

        return resposta(autenticacao.loginProtegido(
                request.login(),
                request.senha(),
                httpRequest.getRemoteAddr()
        ));
    }

    @Operation(summary = "Renovar os tokens e invalidar o refresh anterior")
    @PostMapping("/refresh")
    public TokenResponse renovar(
            @RequestBody(required = false) RefreshTokenRequest request) {
        return resposta(sessoes.renovar(
                request == null ? null : request.refreshToken()
        ));
    }

    @Operation(summary = "Encerrar a sessão atual")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(
            @RequestBody(required = false) LogoutRequest request) {
        sessoes.encerrar(
                request == null ? null : request.refreshToken()
        );
    }

    @Operation(summary = "Encerrar todas as sessões da conta")
    @PostMapping("/logout-todos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutTodos(Authentication authentication) {
        sessoes.encerrarTodas(authentication.getName());
    }

    private TokenResponse resposta(TokensAutenticacao par) {
        TokenAcesso access = par.accessToken();

        return new TokenResponse(
                access.valor(),
                "Bearer",
                access.duracaoSegundos(),
                access.expiraEm(),
                par.refreshToken(),
                par.refreshTokenExpiresAt()
        );
    }
}
