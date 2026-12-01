package com.curso.eventos.api;

import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.Pessoa;
import com.curso.eventos.repository.ContaAcessoRepository;
import com.curso.eventos.repository.PessoaRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CicloTokenApiTest {

    private static final String SENHA = "SenhaSegura2026!";

    @Autowired MockMvc mvc;
    @Autowired PessoaRepository pessoas;
    @Autowired ContaAcessoRepository contas;
    @Autowired PasswordEncoder encoder;

    @Autowired JdbcTemplate jdbc;

    @AfterEach
    void limparDadosDosTestes() {
        String filtro = "token.%16";

        jdbc.update(
            "DELETE FROM sessao_refresh_token WHERE conta_acesso_id IN " +
            "(SELECT id FROM conta_acesso WHERE login LIKE ?)",
            filtro
        );

        jdbc.update(
            "DELETE FROM conta_acesso_perfil WHERE conta_acesso_id IN " +
            "(SELECT id FROM conta_acesso WHERE login LIKE ?)",
            filtro
        );

        jdbc.update(
            "DELETE FROM conta_acesso WHERE login LIKE ?",
            filtro
        );

        jdbc.update(
            "DELETE FROM pessoa WHERE email LIKE ?",
            "token.%16@example.com"
        );
    }


    @Test
    void loginDeveEmitirDoisTokens() throws Exception {
        criarConta("token.login16");

        String resposta = login("token.login16");

        assertNotNull(valor(resposta, "accessToken"));
        assertNotNull(valor(resposta, "refreshToken"));
        assertNotNull(valor(resposta, "refreshTokenExpiresAt"));

        assertNotEquals(
                valor(resposta, "accessToken"),
                valor(resposta, "refreshToken")
        );
    }

    @Test
    void renovacaoDeveRotacionarEImpedirReutilizacao() throws Exception {
        criarConta("token.rotacao16");

        String primeiro = login("token.rotacao16");
        String r1 = valor(primeiro, "refreshToken");

        String segundo = renovar(r1);
        String r2 = valor(segundo, "refreshToken");

        assertNotEquals(r1, r2);

        renovarEsperando401(r1);
        renovarEsperando401(r2);
    }

    @Test
    void logoutDeveImpedirRenovacao() throws Exception {
        criarConta("token.logout16");

        String resposta = login("token.logout16");
        String refresh = valor(resposta, "refreshToken");
        String access = valor(resposta, "accessToken");

        mvc.perform(post("/api/autenticacao/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(refresh)))
                .andExpect(status().isNoContent());

        renovarEsperando401(refresh);

        mvc.perform(get("/api/contas-acesso/me")
                .header("Authorization", "Bearer " + access))
                .andExpect(status().isOk());
    }

    @Test
    void logoutGlobalDeveRevogarTodasAsSessoes() throws Exception {
        criarConta("token.global16");

        String primeiro = login("token.global16");
        String segundo = login("token.global16");

        String r1 = valor(primeiro, "refreshToken");
        String r2 = valor(segundo, "refreshToken");
        String access = valor(primeiro, "accessToken");

        mvc.perform(post("/api/autenticacao/logout-todos")
                .header("Authorization", "Bearer " + access))
                .andExpect(status().isNoContent());

        renovarEsperando401(r1);
        renovarEsperando401(r2);
    }


    @Test
    void refreshAusenteOuEmBrancoRetorna401() throws Exception {
        mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message")
                        .value("Refresh token inválido ou expirado"));

        mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(" ")))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/autenticacao/refresh"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/autenticacao/logout"))
                .andExpect(status().isNoContent());
    }

    @Test
    void contaBloqueadaNaoPodeRenovarSessao() throws Exception {
        ContaAcesso conta = criarConta("token.bloqueio16");

        String resposta = login("token.bloqueio16");
        String refresh = valor(resposta, "refreshToken");

        conta.bloquear();
        contas.saveAndFlush(conta);

        renovarEsperando401(refresh);

        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM sessao_refresh_token " +
                "WHERE conta_acesso_id = ? " +
                "AND motivo_revogacao = 'CONTA_INATIVA' " +
                "AND revogada_em IS NOT NULL",
                Integer.class,
                conta.getId()
        );

        assertEquals(1, total);
    }

    private ContaAcesso criarConta(String login) {
        Pessoa pessoa = pessoas.save(new Pessoa(
                "Teste Aula 16",
                login + "@example.com",
                "52998224725"
        ));

        return contas.save(new ContaAcesso(
                pessoa,
                login,
                encoder.encode(SENHA)
        ));
    }

    private String login(String usuario) throws Exception {
        return mvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"login":"%s","senha":"%s"}
                    """.formatted(usuario, SENHA)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private String renovar(String refresh) throws Exception {
        return mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(refresh)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private void renovarEsperando401(String refresh) throws Exception {
        mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpoRefresh(refresh)))
                .andExpect(status().isUnauthorized());
    }

    private String corpoRefresh(String refresh) {
        return """
                {"refreshToken":"%s"}
                """.formatted(refresh);
    }

    private String valor(String json, String campo) {
        return JsonPath.read(json, "$." + campo);
    }
}
