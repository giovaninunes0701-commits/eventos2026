package com.curso.eventos.domain;

import com.curso.eventos.repository.PessoaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("postgres-test")
class PostgresIntegracaoIT {

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PessoaRepository pessoaRepository;

    @Test
    void deveConsultarPostgreSQLReal() throws SQLException {
        try (Connection conexao = dataSource.getConnection()) {
            assertEquals(
                    "PostgreSQL",
                    conexao.getMetaData().getDatabaseProductName()
            );
            assertEquals(
                    "eventos2026_test",
                    conexao.getCatalog()
            );
        }

        assertTrue(pessoaRepository.count() >= 0);
    }
}
