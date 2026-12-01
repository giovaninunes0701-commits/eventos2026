package com.curso.eventos.application;

public class RefreshTokenInvalidoException extends RuntimeException {
    public RefreshTokenInvalidoException() {
        super("Refresh token inválido ou expirado");
    }
}
