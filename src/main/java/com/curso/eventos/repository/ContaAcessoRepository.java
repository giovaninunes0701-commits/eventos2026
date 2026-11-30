
package com.curso.eventos.repository;

import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.PerfilAcesso;
import com.curso.eventos.domain.StatusContaAcesso;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContaAcessoRepository
        extends JpaRepository<ContaAcesso, Long> {

    boolean existsByLoginIgnoreCase(String login);

    boolean existsByPessoaId(Long pessoaId);

    @EntityGraph(attributePaths = {"pessoa", "perfis"})
    Optional<ContaAcesso> findByLoginIgnoreCase(String login);

    @EntityGraph(attributePaths = {"pessoa", "perfis"})
    Optional<ContaAcesso> findById(Long id);

    // Aula 14 - Contar contas ativas com determinado perfil
    @Query("""
            SELECT COUNT(DISTINCT c.id)
            FROM ContaAcesso c
            JOIN c.perfis perfil
            WHERE c.status = :status
              AND perfil = :perfil
            """)
    long contarPorStatusEPerfil(
            @Param("status") StatusContaAcesso status,
            @Param("perfil") PerfilAcesso perfil
    );
}
