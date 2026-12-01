package com.curso.eventos.repository;

import com.curso.eventos.domain.SessaoRefreshToken;
import com.curso.eventos.domain.MotivoRevogacaoRefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface SessaoRefreshTokenRepository
        extends JpaRepository<SessaoRefreshToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s FROM SessaoRefreshToken s
            JOIN FETCH s.conta
            WHERE s.tokenHash = :hash
            """)
    Optional<SessaoRefreshToken> buscarPorHashParaAtualizacao(
            @Param("hash") String hash
    );

    @Modifying
    @Query("""
            UPDATE SessaoRefreshToken s
            SET s.revogadaEm = :agora,
                s.motivoRevogacao = :motivo
            WHERE s.familiaId = :familiaId
              AND s.revogadaEm IS NULL
            """)
    int revogarFamilia(
            @Param("familiaId") String familiaId,
            @Param("agora") Instant agora,
            @Param("motivo") MotivoRevogacaoRefreshToken motivo
    );

    @Modifying
    @Query("""
            UPDATE SessaoRefreshToken s
            SET s.revogadaEm = :agora,
                s.motivoRevogacao = :motivo
            WHERE s.conta.id = :contaId
              AND s.revogadaEm IS NULL
            """)
    int revogarTodasDaConta(
            @Param("contaId") Long contaId,
            @Param("agora") Instant agora,
            @Param("motivo") MotivoRevogacaoRefreshToken motivo
    );
}
