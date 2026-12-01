package com.curso.eventos.domain;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "sessao_refresh_token")
public class SessaoRefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_acesso_id", nullable = false)
    private ContaAcesso conta;

    @Column(name = "familia_id", nullable = false, length = 36)
    private String familiaId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "ultima_atividade_em", nullable = false)
    private Instant ultimaAtividadeEm;

    @Column(name = "expira_em", nullable = false)
    private Instant expiraEm;

    @Column(name = "utilizada_em")
    private Instant utilizadaEm;

    @Column(name = "revogada_em")
    private Instant revogadaEm;

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo_revogacao", length = 30)
    private MotivoRevogacaoRefreshToken motivoRevogacao;

    protected SessaoRefreshToken() {
    }

    public SessaoRefreshToken(
            ContaAcesso conta,
            String familiaId,
            String tokenHash,
            Instant criadaEm,
            Instant expiraEm) {

        this.conta = Objects.requireNonNull(conta);
        this.familiaId = Objects.requireNonNull(familiaId);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.criadaEm = Objects.requireNonNull(criadaEm);
        this.expiraEm = Objects.requireNonNull(expiraEm);

        if (!expiraEm.isAfter(criadaEm)) {
            throw new IllegalArgumentException("Expiracao invalida");
        }

        this.ultimaAtividadeEm = criadaEm;
    }

    public boolean expirouPorInatividade(Instant agora, Duration limite) {
        return !agora.isBefore(ultimaAtividadeEm.plus(limite));
    }

    public boolean expirouAbsolutamente(Instant agora) {
        return !agora.isBefore(expiraEm);
    }

    public boolean foiUtilizada() {
        return utilizadaEm != null;
    }

    public boolean estaRevogada() {
        return revogadaEm != null;
    }

    public void marcarUtilizada(Instant agora) {
        if (foiUtilizada() || estaRevogada()) {
            throw new IllegalStateException("Token indisponivel");
        }
        this.utilizadaEm = Objects.requireNonNull(agora);
    }

    public void revogar(
            Instant agora,
            MotivoRevogacaoRefreshToken motivo) {
        if (!estaRevogada()) {
            this.revogadaEm = Objects.requireNonNull(agora);
            this.motivoRevogacao = Objects.requireNonNull(motivo);
        }
    }

    public Long getId() { return id; }
    public ContaAcesso getConta() { return conta; }
    public String getFamiliaId() { return familiaId; }
    public String getTokenHash() { return tokenHash; }
    public Instant getCriadaEm() { return criadaEm; }
    public Instant getUltimaAtividadeEm() { return ultimaAtividadeEm; }
    public Instant getExpiraEm() { return expiraEm; }
    public Instant getUtilizadaEm() { return utilizadaEm; }
    public Instant getRevogadaEm() { return revogadaEm; }
    public MotivoRevogacaoRefreshToken getMotivoRevogacao() {
        return motivoRevogacao;
    }
}
