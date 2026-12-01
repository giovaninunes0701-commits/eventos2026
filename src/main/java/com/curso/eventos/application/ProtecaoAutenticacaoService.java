package com.curso.eventos.application;

import com.curso.eventos.config.ProtecaoAutenticacaoProperties;
import com.curso.eventos.domain.*;
import com.curso.eventos.repository.ProtecaoAutenticacaoRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class ProtecaoAutenticacaoService {

    private final ProtecaoAutenticacaoRepository repository;
    private final AuditoriaSegurancaService auditoria;
    private final ProtecaoAutenticacaoProperties politica;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public ProtecaoAutenticacaoService(
            ProtecaoAutenticacaoRepository repository,
            AuditoriaSegurancaService auditoria,
            ProtecaoAutenticacaoProperties politica,
            JdbcTemplate jdbc,
            Clock clock) {
        this.repository = repository;
        this.auditoria = auditoria;
        this.politica = politica;
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Transactional
    public boolean permitirTentativa(String login, String origem) {
        String chave = hashLogin(login);

        boolean bloqueada = repository.findByChaveLogin(chave)
                .map(p -> p.estaBloqueada(clock.instant()))
                .orElse(false);

        if (bloqueada) {
            auditoria.registrar(
                    TipoEventoSeguranca.LOGIN_RECUSADO_BLOQUEIO,
                    null, null, chave, origem
            );
        }

        return !bloqueada;
    }

    @Transactional
    public void registrarFalha(String login, String origem) {
        String chave = hashLogin(login);

        jdbc.update("""
                INSERT INTO protecao_autenticacao
                    (chave_login, falhas_consecutivas)
                VALUES (?, 0)
                ON CONFLICT DO NOTHING
                """, chave);

        ProtecaoAutenticacao protecao = repository
                .buscarParaAtualizacao(chave)
                .orElseThrow(() -> new IllegalStateException(
                        "Registro de protecao nao encontrado"));

        boolean ativouBloqueio = protecao.registrarFalha(
                clock.instant(),
                politica.maxFailedAttempts(),
                politica.failureWindow(),
                politica.lockDuration()
        );

        auditoria.registrar(
                TipoEventoSeguranca.LOGIN_FALHA,
                null, null, chave, origem
        );

        if (ativouBloqueio) {
            auditoria.registrar(
                    TipoEventoSeguranca.BLOQUEIO_TEMPORARIO_ATIVADO,
                    null, null, chave, origem
            );
        }
    }

    @Transactional
    public void registrarSucesso(
            String login, Long contaId, String origem) {

        String chave = hashLogin(login);

        repository.buscarParaAtualizacao(chave)
                .ifPresent(ProtecaoAutenticacao::registrarSucesso);

        auditoria.registrar(
                TipoEventoSeguranca.LOGIN_SUCESSO,
                contaId, contaId, chave, origem
        );
    }

    public String hashLogin(String login) {
        String normalizado = login == null
                ? ""
                : login.trim().toLowerCase(Locale.ROOT);

        try {
            byte[] resultado = MessageDigest
                    .getInstance("SHA-256")
                    .digest(normalizado.getBytes(
                            StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(resultado);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 indisponivel", exception);
        }
    }
}
