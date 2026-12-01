package com.curso.eventos.api;

import com.curso.eventos.application.ProtecaoAutenticacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("postgres-test")
class ProtecaoAutenticacaoPostgresIT {

    @Autowired ProtecaoAutenticacaoService protecao;
    @Autowired JdbcTemplate jdbc;

    @Test
    void duasFalhasConcorrentesDevemProduzirCinco()
            throws Exception {

        String login = "aula17.concorrencia." +
                UUID.randomUUID().toString().substring(0, 12);

        String chave = protecao.hashLogin(login);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch preparadas = new CountDownLatch(2);
        CountDownLatch largada = new CountDownLatch(1);

        try {
            for (int i = 0; i < 3; i++) {
                protecao.registrarFalha(login, "127.0.0.1");
            }

            Callable<Void> tentativa = () -> {
                preparadas.countDown();

                if (!largada.await(15, TimeUnit.SECONDS)) {
                    throw new IllegalStateException(
                            "Tempo limite aguardando inicio");
                }

                protecao.registrarFalha(login, "127.0.0.1");
                return null;
            };

            Future<Void> primeira = executor.submit(tentativa);
            Future<Void> segunda = executor.submit(tentativa);

            assertTrue(preparadas.await(15, TimeUnit.SECONDS));
            largada.countDown();

            primeira.get(30, TimeUnit.SECONDS);
            segunda.get(30, TimeUnit.SECONDS);

            Integer falhas = jdbc.queryForObject(
                    "SELECT falhas_consecutivas " +
                    "FROM protecao_autenticacao " +
                    "WHERE chave_login = ?",
                    Integer.class,
                    chave
            );

            Integer bloqueios = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM evento_seguranca " +
                    "WHERE identificador_hash = ? " +
                    "AND tipo = 'BLOQUEIO_TEMPORARIO_ATIVADO'",
                    Integer.class,
                    chave
            );

            Integer eventosFalha = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM evento_seguranca " +
                    "WHERE identificador_hash = ? " +
                    "AND tipo = 'LOGIN_FALHA'",
                    Integer.class,
                    chave
            );

            assertEquals(5, falhas);
            assertEquals(1, bloqueios);
            assertEquals(5, eventosFalha);

            assertFalse(
                    protecao.permitirTentativa(login, "127.0.0.1")
            );

        } finally {
            largada.countDown();
            executor.shutdownNow();

            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Threads de teste nao encerradas");
            }

            jdbc.update(
                    "DELETE FROM evento_seguranca " +
                    "WHERE identificador_hash = ?",
                    chave
            );

            jdbc.update(
                    "DELETE FROM protecao_autenticacao " +
                    "WHERE chave_login = ?",
                    chave
            );
        }
    }

    @Test
    void normalizacaoDoLoginPreservaMesmaChave() {
        assertEquals(
                protecao.hashLogin("  ANA.SOUZA  "),
                protecao.hashLogin("ana.souza")
        );
    }
}
