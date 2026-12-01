package com.curso.eventos.application;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class AutenticacaoService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final SessaoAutenticacaoService sessoes;
    private final ProtecaoAutenticacaoService protecao;
    private final com.curso.eventos.repository.ContaAcessoRepository contas;

    public AutenticacaoService(
            AuthenticationManager authenticationManager,
            TokenService tokenService,
            SessaoAutenticacaoService sessoes,
            ProtecaoAutenticacaoService protecao,
            com.curso.eventos.repository.ContaAcessoRepository contas) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.sessoes = sessoes;
        this.protecao = protecao;
        this.contas = contas;
    }

    public TokensAutenticacao loginProtegido(
            String login,
            String senha,
            String origem) {

        if (!protecao.permitirTentativa(login, origem)) {
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Login ou senha invalidos");
        }

        Authentication usuario;

        try {
            usuario = autenticarCredenciais(login, senha);
        } catch (AuthenticationException exception) {
            protecao.registrarFalha(login, origem);
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Login ou senha invalidos");
        }

        TokensAutenticacao par = sessoes.iniciar(usuario);

        Long contaId = contas.findByLoginIgnoreCase(usuario.getName())
                .map(com.curso.eventos.domain.ContaAcesso::getId)
                .orElse(null);

        protecao.registrarSucesso(login, contaId, origem);

        return par;
    }

    public TokenAcesso autenticar(String login, String senha) {
        return tokenService.emitir(autenticarCredenciais(login, senha));
    }

    public Authentication autenticarCredenciais(String login, String senha) {
        try {
            return authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(login, senha)
            );
        } catch (AuthenticationException exception) {
            throw new org.springframework.security.authentication.BadCredentialsException(
                    "Login ou senha invalidos");
        }
    }
}
