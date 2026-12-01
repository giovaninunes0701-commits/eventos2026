package com.curso.eventos.application;

import com.curso.eventos.config.RefreshTokenProperties;
import com.curso.eventos.domain.*;
import com.curso.eventos.repository.*;

import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class SessaoAutenticacaoService {

    private final SessaoRefreshTokenRepository sessoes;
    private final ContaAcessoRepository contas;
    private final TokenService tokens;
    private final RefreshTokenProperties properties;
    private final Clock clock;
    private final AuditoriaSegurancaService auditoria;
    private final SecureRandom random = new SecureRandom();

    public SessaoAutenticacaoService(
            SessaoRefreshTokenRepository sessoes,
            ContaAcessoRepository contas,
            TokenService tokens,
            RefreshTokenProperties properties,
            Clock clock,
            AuditoriaSegurancaService auditoria) {
        this.sessoes = sessoes;
        this.contas = contas;
        this.tokens = tokens;
        this.properties = properties;
        this.clock = clock;
        this.auditoria = auditoria;
    }

    @Transactional
    public TokensAutenticacao iniciar(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new RefreshTokenInvalidoException();
        }

        ContaAcesso conta = contas
                .findByLoginIgnoreCase(authentication.getName())
                .orElseThrow(RefreshTokenInvalidoException::new);

        if (!conta.podeAutenticar()) {
            throw new RefreshTokenInvalidoException();
        }

        Instant agora = clock.instant();

        return emitirPar(
                conta,
                authentication,
                UUID.randomUUID().toString(),
                agora,
                agora.plus(properties.absoluteExpiration())
        );
    }

    @Transactional(noRollbackFor = RefreshTokenInvalidoException.class)
    public TokensAutenticacao renovar(String refreshToken) {
        try {
            SessaoRefreshToken sessao = localizar(refreshToken);
            Instant agora = clock.instant();

            if (sessao.foiUtilizada() || sessao.estaRevogada()) {
                revogarFamilia(sessao, agora,
                        MotivoRevogacaoRefreshToken.REUTILIZACAO);
                throw new RefreshTokenInvalidoException();
            }

            if (!sessao.getConta().podeAutenticar()) {
                revogarFamilia(sessao, agora,
                        MotivoRevogacaoRefreshToken.CONTA_INATIVA);
                throw new RefreshTokenInvalidoException();
            }

            if (sessao.expirouAbsolutamente(agora)) {
                revogarFamilia(sessao, agora,
                        MotivoRevogacaoRefreshToken.EXPIRACAO_ABSOLUTA);
                throw new RefreshTokenInvalidoException();
            }

            if (sessao.expirouPorInatividade(
                    agora, properties.idleTimeout())) {
                revogarFamilia(sessao, agora,
                        MotivoRevogacaoRefreshToken.INATIVIDADE);
                throw new RefreshTokenInvalidoException();
            }

            sessao.marcarUtilizada(agora);

            ContaAcesso conta = sessao.getConta();

            var autoridades = conta.getPerfis().stream()
                    .map(perfil -> new SimpleGrantedAuthority(
                            "ROLE_" + perfil.name()))
                    .toList();

            Authentication autenticacao =
                    UsernamePasswordAuthenticationToken.authenticated(
                            conta.getLogin(),
                            null,
                            autoridades
                    );

            TokensAutenticacao par = emitirPar(
                    conta,
                    autenticacao,
                    sessao.getFamiliaId(),
                    agora,
                    sessao.getExpiraEm()
            );

            auditoria.registrar(
                    TipoEventoSeguranca.REFRESH_SUCESSO,
                    conta.getId(),
                    conta.getId(),
                    null,
                    null
            );

            return par;
        } catch (RefreshTokenInvalidoException exception) {
            auditoria.registrar(
                    TipoEventoSeguranca.REFRESH_FALHA,
                    null, null, null, null
            );
            throw exception;
        }
    }

    @Transactional
    public void encerrar(String refreshToken) {
        if (!formatoValido(refreshToken)) {
            return;
        }

        String hash = calcularHash(refreshToken);

        sessoes.buscarPorHashParaAtualizacao(hash)
                .ifPresent(sessao -> {
                    revogarFamilia(
                            sessao,
                            clock.instant(),
                            MotivoRevogacaoRefreshToken.LOGOUT
                    );

                    Long contaId = sessao.getConta().getId();

                    auditoria.registrar(
                            TipoEventoSeguranca.LOGOUT,
                            contaId, contaId, null, null
                    );
                });
    }

    @Transactional
    public void encerrarTodas(String login) {
        ContaAcesso conta = contas.findByLoginIgnoreCase(login)
                .orElseThrow(RefreshTokenInvalidoException::new);

        sessoes.revogarTodasDaConta(
                conta.getId(),
                clock.instant(),
                MotivoRevogacaoRefreshToken.LOGOUT_GLOBAL
        );

        auditoria.registrar(
                TipoEventoSeguranca.LOGOUT_GLOBAL,
                conta.getId(),
                conta.getId(),
                null,
                null
        );
    }

    private TokensAutenticacao emitirPar(
            ContaAcesso conta,
            Authentication authentication,
            String familiaId,
            Instant agora,
            Instant expiraEm) {

        String refreshToken = gerarRefreshToken();
        String hash = calcularHash(refreshToken);

        SessaoRefreshToken sessao = new SessaoRefreshToken(
                conta,
                familiaId,
                hash,
                agora,
                expiraEm
        );

        sessoes.save(sessao);

        TokenAcesso accessToken = tokens.emitir(
                authentication, familiaId);

        return new TokensAutenticacao(
                accessToken,
                refreshToken,
                expiraEm
        );
    }

    private SessaoRefreshToken localizar(String refreshToken) {
        if (!formatoValido(refreshToken)) {
            throw new RefreshTokenInvalidoException();
        }

        return sessoes.buscarPorHashParaAtualizacao(
                calcularHash(refreshToken)
        ).orElseThrow(RefreshTokenInvalidoException::new);
    }

    private void revogarFamilia(
            SessaoRefreshToken sessao,
            Instant agora,
            MotivoRevogacaoRefreshToken motivo) {

        sessoes.revogarFamilia(
                sessao.getFamiliaId(),
                agora,
                motivo
        );
    }

    private boolean formatoValido(String token) {
        return token != null &&
                token.matches("[A-Za-z0-9_-]{43}");
    }

    private String gerarRefreshToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private String calcularHash(String token) {
        try {
            byte[] hash = MessageDigest
                    .getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 indisponivel", exception);
        }
    }
}
