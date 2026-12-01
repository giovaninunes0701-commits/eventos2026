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

    public AutenticacaoService(
            AuthenticationManager authenticationManager,
            TokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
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
