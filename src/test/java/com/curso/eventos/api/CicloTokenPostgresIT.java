package com.curso.eventos.api;

import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.Pessoa;
import com.curso.eventos.repository.ContaAcessoRepository;
import com.curso.eventos.repository.PessoaRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres-test")
class CicloTokenPostgresIT {

    @Autowired MockMvc mvc;
    @Autowired PessoaRepository pessoas;
    @Autowired ContaAcessoRepository contas;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;

    @Test
    void deveValidarCicloCompletoNoPostgres() throws Exception {
        Long pessoaId = null;
        Long contaId = null;

        String login = "aula16pg." +
                UUID.randomUUID().toString().substring(0, 12);
        String senha = "SenhaTemporaria2026!";

        try {
            Pessoa pessoa = pessoas.save(new Pessoa(
                    "Teste Temporario Aula 16",
                    login + "@example.com",
                    gerarCpf()
            ));
            pessoaId = pessoa.getId();

            ContaAcesso conta = contas.save(new ContaAcesso(
                    pessoa, login, encoder.encode(senha)
            ));
            contaId = conta.getId();

            String primeiro = autenticar(login, senha);
            String r1 = valor(primeiro, "refreshToken");

            String segundo = renovar(r1);
            String r2 = valor(segundo, "refreshToken");

            assertNotEquals(r1, r2);

            rejeitarRenovacao(r1);
            rejeitarRenovacao(r2);

            Long hashesValidos = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM sessao_refresh_token " +
                    "WHERE conta_acesso_id = ? " +
                    "AND LENGTH(token_hash) = 64",
                    Long.class,
                    contaId
            );
            assertTrue(hashesValidos >= 2);

            String terceiro = autenticar(login, senha);
            String r3 = valor(terceiro, "refreshToken");

            mvc.perform(post("/api/autenticacao/logout")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(corpo(r3)))
                    .andExpect(status().isNoContent());

            rejeitarRenovacao(r3);

            String quarto = autenticar(login, senha);
            String quinto = autenticar(login, senha);

            String r4 = valor(quarto, "refreshToken");
            String r5 = valor(quinto, "refreshToken");

            mvc.perform(post("/api/autenticacao/logout-todos")
                    .header(
                            "Authorization",
                            "Bearer " + valor(quarto, "accessToken")
                    ))
                    .andExpect(status().isNoContent());

            rejeitarRenovacao(r4);
            rejeitarRenovacao(r5);

        } finally {
            if (contaId != null) {
                jdbc.update(
                        "DELETE FROM sessao_refresh_token " +
                        "WHERE conta_acesso_id = ?", contaId
                );
                jdbc.update(
                        "DELETE FROM conta_acesso_perfil " +
                        "WHERE conta_acesso_id = ?", contaId
                );
                jdbc.update(
                        "DELETE FROM conta_acesso WHERE id = ?", contaId
                );
            }
            if (pessoaId != null) {
                jdbc.update(
                        "DELETE FROM pessoa WHERE id = ?", pessoaId
                );
            }
        }
    }

    private String autenticar(String login, String senha)
            throws Exception {
        return mvc.perform(post("/api/autenticacao/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"login":"%s","senha":"%s"}
                    """.formatted(login, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private String renovar(String token) throws Exception {
        return mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(token)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private void rejeitarRenovacao(String token) throws Exception {
        mvc.perform(post("/api/autenticacao/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo(token)))
                .andExpect(status().isUnauthorized());
    }

    private String corpo(String token) {
        return "{\"refreshToken\":\"" + token + "\"}";
    }

    private String valor(String json, String campo) {
        return JsonPath.read(json, "$." + campo);
    }

    private String gerarCpf() {
        for (int tentativa = 0; tentativa < 100; tentativa++) {
            String base = "%09d".formatted(
                    ThreadLocalRandom.current()
                            .nextInt(100000000, 1000000000)
            );
            String dez = base + digito(base);
            String cpf = dez + digito(dez);

            if (base.chars().distinct().count() > 1
                    && !pessoas.existsByCpf(cpf)) {
                return cpf;
            }
        }
        throw new IllegalStateException("Nao foi possivel gerar CPF de teste");
    }

    private int digito(String parcial) {
        int soma = 0;
        int peso = parcial.length() + 1;

        for (int i = 0; i < parcial.length(); i++) {
            soma += Character.digit(parcial.charAt(i), 10) * (peso - i);
        }

        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
