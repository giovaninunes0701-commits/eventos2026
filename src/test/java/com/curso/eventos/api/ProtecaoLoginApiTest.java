package com.curso.eventos.api;

import com.curso.eventos.application.ProtecaoAutenticacaoService;
import com.curso.eventos.domain.*;
import com.curso.eventos.repository.*;
import org.junit.jupiter.api.Test;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProtecaoLoginApiTest {

    @Autowired MockMvc mvc;
    @Autowired PessoaRepository pessoas;
    @Autowired ContaAcessoRepository contas;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager entityManager;
    @Autowired ProtecaoAutenticacaoService protecao;

    @Test
    void cincoErrosBloqueiamMesmoComSenhaCorreta() throws Exception {
        String login = "protecao.bloqueio17";
        criarConta(login);

        for (int i = 0; i < 5; i++) {
            tentarLogin(login, "SenhaErrada2026!", 401);
        }

        tentarLogin(login, "SenhaSegura2026!", 401);

        String chave = protecao.hashLogin(login);

        Integer falhas = jdbc.queryForObject(
                "SELECT falhas_consecutivas " +
                "FROM protecao_autenticacao WHERE chave_login = ?",
                Integer.class, chave
        );

        Integer recusas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM evento_seguranca " +
                "WHERE identificador_hash = ? " +
                "AND tipo = 'LOGIN_RECUSADO_BLOQUEIO'",
                Integer.class, chave
        );

        assertEquals(5, falhas);
        assertEquals(1, recusas);
    }

    @Test
    void sucessoDeveLimparFalhas() throws Exception {
        String login = "protecao.sucesso17";
        criarConta(login);

        tentarLogin(login, "SenhaErrada2026!", 401);
        tentarLogin(login, "SenhaErrada2026!", 401);
        tentarLogin(login, "SenhaSegura2026!", 200);

        entityManager.flush();

        Integer falhas = jdbc.queryForObject(
                "SELECT falhas_consecutivas " +
                "FROM protecao_autenticacao WHERE chave_login = ?",
                Integer.class, protecao.hashLogin(login)
        );

        assertEquals(0, falhas);
    }

    private void criarConta(String login) {
        Pessoa pessoa = pessoas.save(new Pessoa(
                "Usuario Aula 17",
                login + "@example.com",
                "52998224725"
        ));

        contas.save(new ContaAcesso(
                pessoa,
                login,
                encoder.encode("SenhaSegura2026!")
        ));
    }

    private void tentarLogin(
            String login, String senha, int statusEsperado)
            throws Exception {

        mvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"login":"%s","senha":"%s"}
                        """.formatted(login, senha)))
                .andExpect(status().is(statusEsperado));
    }
}
