package com.curso.eventos.api;

import com.curso.eventos.application.ContaAcessoService;
import com.curso.eventos.domain.*;
import com.curso.eventos.repository.*;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditoriaOperacoesSensiveisTest {

    @Autowired MockMvc mvc;
    @Autowired PessoaRepository pessoas;
    @Autowired ContaAcessoRepository contas;
    @Autowired ContaAcessoService service;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    @Test
    void registraRefreshLogoutELegadoDeAuditoria() throws Exception {
        ContaAcesso conta = criarConta(
                "auditoria.tokens17",
                "auditoria.tokens17@example.com",
                "52998224725"
        );

        String login = mvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"login":"auditoria.tokens17",
                         "senha":"SenhaSegura2026!"}
                        """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String refresh = JsonPath.read(login, "$.refreshToken");
        String access = JsonPath.read(login, "$.accessToken");

        String renovado = mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(refresh)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String novoRefresh = JsonPath.read(renovado, "$.refreshToken");

        em.flush();
        int falhasAntes = totalPorTipo("REFRESH_FALHA");

        mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo("invalido")))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/autenticacao/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(novoRefresh)))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/autenticacao/logout-todos")
                .header("Authorization", "Bearer " + access))
                .andExpect(status().isNoContent());

        em.flush();

        assertEquals(falhasAntes + 1, totalPorTipo("REFRESH_FALHA"));
        assertEquals(1, totalDaConta("REFRESH_SUCESSO", conta.getId()));
        assertEquals(1, totalDaConta("LOGOUT", conta.getId()));
        assertEquals(1, totalDaConta("LOGOUT_GLOBAL", conta.getId()));
    }

    @Test
    @WithMockUser(username = "auditoria.admin17",
                  roles = "ADMINISTRADOR")
    void registraAlteracoesAdministrativas() {
        ContaAcesso administrador = criarConta(
                "auditoria.admin17",
                "auditoria.admin17@example.com",
                "52998224725"
        );

        administrador.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        contas.flush();

        Pessoa pessoa = pessoas.save(new Pessoa(
                "Conta Auditada",
                "auditoria.alvo17@example.com",
                "11144477735"
        ));

        ContaAcesso alvo = service.cadastrar(
                pessoa.getId(),
                "auditoria.alvo17",
                "SenhaSegura2026!"
        );

        service.alterarPerfis(
                alvo.getId(),
                Set.of(PerfilAcesso.OPERADOR,
                       PerfilAcesso.ADMINISTRADOR)
        );

        service.bloquear(alvo.getId());
        service.ativar(alvo.getId());

        service.alterarSenha(
                alvo.getId(),
                "SenhaSegura2026!",
                "SenhaNova2026!"
        );

        em.flush();

        assertEquals(1, totalDaConta("CONTA_CRIADA", alvo.getId()));
        assertEquals(1, totalDaConta("PERFIS_ALTERADOS", alvo.getId()));
        assertEquals(2, totalDaConta("STATUS_ALTERADO", alvo.getId()));
        assertEquals(1, totalDaConta("SENHA_ALTERADA", alvo.getId()));

        Integer atribuicoes = jdbc.queryForObject(
                "SELECT COUNT(*) FROM evento_seguranca " +
                "WHERE ator_conta_id = ? AND alvo_conta_id = ?",
                Integer.class,
                administrador.getId(),
                alvo.getId()
        );

        assertEquals(4, atribuicoes);
    }

    private ContaAcesso criarConta(
            String login, String email, String cpf) {

        Pessoa pessoa = pessoas.save(
                new Pessoa("Teste Auditoria", email, cpf)
        );

        return contas.save(new ContaAcesso(
                pessoa,
                login,
                encoder.encode("SenhaSegura2026!")
        ));
    }

    private int totalPorTipo(String tipo) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM evento_seguranca WHERE tipo = ?",
                Integer.class, tipo
        );
    }

    private int totalDaConta(String tipo, Long id) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM evento_seguranca " +
                "WHERE tipo = ? AND alvo_conta_id = ?",
                Integer.class, tipo, id
        );
    }

    private String corpo(String token) {
        return """
                {"refreshToken":"%s"}
                """.formatted(token);
    }
}
