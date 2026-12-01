package com.curso.eventos.repository;

import com.curso.eventos.domain.ProtecaoAutenticacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ProtecaoAutenticacaoRepository
        extends JpaRepository<ProtecaoAutenticacao, Long> {

    Optional<ProtecaoAutenticacao> findByChaveLogin(String chaveLogin);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM ProtecaoAutenticacao p
            WHERE p.chaveLogin = :chave
            """)
    Optional<ProtecaoAutenticacao> buscarParaAtualizacao(
            @Param("chave") String chave);
}
