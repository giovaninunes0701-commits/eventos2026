
package com.curso.eventos.api;

import com.curso.eventos.application.ContaAcessoService;
import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.PerfilAcesso;
import com.curso.eventos.domain.Pessoa;
import com.curso.eventos.repository.ContaAcessoRepository;
import com.curso.eventos.repository.PessoaRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContaAcessoSecurityTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    PessoaRepository pessoas;

    @Autowired
    ContaAcessoRepository repositorioContas;

    @Autowired
    ContaAcessoService contas;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void healthPublicoRetorna200() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    @Test
    void eventosSemAutenticacaoRetorna401() throws Exception {
        mvc.perform(get("/api/eventos"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cadastroSemAutenticacaoRetorna401() throws Exception {
        mvc.perform(post("/api/contas-acesso")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pessoaId": 999,
                                  "login": "nova.conta",
                                  "senha": "SenhaSegura2026!"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    @WithMockUser(roles = "ADMINISTRADOR")
    void cadastroArmazenaSenhaComBCrypt() {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Teste Seguranca",
                        "seguranca.aula12@example.com",
                        "52998224725"
                )
        );

        String senha = "SenhaSegura2026!";

        ContaAcesso conta = contas.cadastrar(
                pessoa.getId(),
                "teste.seg.aula12",
                senha
        );

        assertNotNull(conta.getId());
        assertNotEquals(senha, conta.getSenhaHash());
        assertTrue(conta.getSenhaHash().startsWith("{bcrypt}"));
        assertTrue(passwordEncoder.matches(senha, conta.getSenhaHash()));
    }

    @Test
    @Transactional
    void loginCorretoPermiteConsultarMinhaConta() throws Exception {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Usuario Login",
                        "login.aula12@example.com",
                        "52998224725"
                )
        );

        criarContaDeTeste(
                pessoa,
                "login.aula12",
                "SenhaSegura2026!"
        );

        String token = obterToken(
                "login.aula12",
                "SenhaSegura2026!"
        );

        mvc.perform(get("/api/contas-acesso/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("login.aula12"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    @Transactional
    void senhaIncorretaRetorna401() throws Exception {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Usuario Senha",
                        "senha.aula12@example.com",
                        "52998224725"
                )
        );

        criarContaDeTeste(
                pessoa,
                "senha.aula12",
                "SenhaSegura2026!"
        );

        mvc.perform(post("/api/autenticacao/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "login": "senha.aula12",
                                  "senha": "SenhaIncorreta2026!"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void contaBloqueadaRetorna401() throws Exception {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Usuario Bloqueado",
                        "bloqueado.aula12@example.com",
                        "52998224725"
                )
        );

        ContaAcesso conta = criarContaDeTeste(
                pessoa,
                "bloqueado.aula12",
                "SenhaSegura2026!"
        );

        conta.bloquear();
        repositorioContas.flush();

        mvc.perform(post("/api/autenticacao/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "login": "bloqueado.aula12",
                                  "senha": "SenhaSegura2026!"
                                }
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void alterarSenhaInvalidaCredencialAnterior() throws Exception {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Usuario Troca",
                        "troca.aula12@example.com",
                        "52998224725"
                )
        );

        criarContaDeTeste(
                pessoa,
                "troca.aula12",
                "SenhaAntiga2026!"
        );

        String tokenAntigo = obterToken(
                "troca.aula12",
                "SenhaAntiga2026!"
        );

        mvc.perform(get("/api/contas-acesso/me")
                        .header("Authorization", "Bearer " + tokenAntigo))
                .andExpect(status().isOk());

        mvc.perform(put("/api/contas-acesso/me/senha")
                        .header("Authorization", "Bearer " + tokenAntigo)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaAntiga2026!",
                                  "novaSenha": "SenhaNova2026!"
                                }
                                """))
                .andExpect(status().isNoContent());

        mvc.perform(post("/api/autenticacao/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "login": "troca.aula12",
                                  "senha": "SenhaAntiga2026!"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        String tokenNovo = obterToken(
                "troca.aula12",
                "SenhaNova2026!"
        );

        mvc.perform(get("/api/contas-acesso/me")
                        .header("Authorization", "Bearer " + tokenNovo))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    void operadorNaoPodeCriarContaRetorna403() throws Exception {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Operador Teste",
                        "operador.aula14@example.com",
                        "52998224725"
                )
        );

        criarContaDeTeste(
                pessoa,
                "operador.aula14",
                "SenhaSegura2026!"
        );

        String token = obterToken(
                "operador.aula14",
                "SenhaSegura2026!"
        );

        mvc.perform(post("/api/contas-acesso")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pessoaId": 999,
                                  "login": "outra.conta",
                                  "senha": "SenhaSegura2026!"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    void administradorPodeCriarContaRetorna201() throws Exception {
        Pessoa pessoaAdmin = pessoas.save(
                new Pessoa(
                        "Administrador Teste",
                        "administrador.aula14@example.com",
                        "52998224725"
                )
        );

        ContaAcesso administrador = criarContaDeTeste(
                pessoaAdmin,
                "administrador.aula14",
                "SenhaAdminSegura2026!"
        );

        administrador.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        repositorioContas.flush();

        Pessoa novaPessoa = pessoas.save(
                new Pessoa(
                        "Nova Pessoa",
                        "nova.pessoa.aula14@example.com",
                        "11144477735"
                )
        );

        String tokenAdmin = obterToken(
                "administrador.aula14",
                "SenhaAdminSegura2026!"
        );

        mvc.perform(post("/api/contas-acesso")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pessoaId": %d,
                                  "login": "nova.conta.aula14",
                                  "senha": "SenhaSegura2026!"
                                }
                                """.formatted(novaPessoa.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("nova.conta.aula14"));
    }

    @Test
    void contratoOpenApiDocumentaAutenticacao() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(
                        "$.components.securitySchemes.bearerAuth.scheme"
                ).value("bearer"))
                .andExpect(jsonPath(
                        "$.security[0].bearerAuth"
                ).exists());
    }


    @Test
    @Transactional
    @WithMockUser(
            username = "admin.proprio",
            roles = {"OPERADOR", "ADMINISTRADOR"}
    )
    void administradorNaoPodeBloquearPropriaConta() {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Administrador Protegido",
                        "admin.proprio.aula14@example.com",
                        "52998224725"
                )
        );

        ContaAcesso admin = criarContaDeTeste(
                pessoa,
                "admin.proprio",
                "SenhaSegura2026!"
        );

        admin.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        repositorioContas.flush();

        assertThrows(
                IllegalArgumentException.class,
                () -> contas.bloquear(admin.getId())
        );

        assertTrue(admin.podeAutenticar());
    }

    @Test
    @Transactional
    @WithMockUser(
            username = "outro.administrador",
            roles = {"OPERADOR", "ADMINISTRADOR"}
    )
    void ultimoAdministradorAtivoNaoPodeSerBloqueado() {
        Pessoa pessoa = pessoas.save(
                new Pessoa(
                        "Ultimo Administrador",
                        "ultimo.admin.aula14@example.com",
                        "52998224725"
                )
        );

        ContaAcesso admin = criarContaDeTeste(
                pessoa,
                "ultimo.admin",
                "SenhaSegura2026!"
        );

        admin.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        repositorioContas.flush();

        assertThrows(
                IllegalArgumentException.class,
                () -> contas.bloquear(admin.getId())
        );

        assertTrue(admin.podeAutenticar());
    }

    private ContaAcesso criarContaDeTeste(
            Pessoa pessoa,
            String login,
            String senha) {

        ContaAcesso conta = new ContaAcesso(
                pessoa,
                login,
                passwordEncoder.encode(senha)
        );

        return repositorioContas.save(conta);
    }

    private String obterToken(String login, String senha) throws Exception {
        var resposta = mvc.perform(post("/api/autenticacao/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login":"%s","senha":"%s"}
                                """.formatted(login, senha)))
                .andExpect(status().isOk())
                .andReturn();

        return com.jayway.jsonpath.JsonPath.read(
                resposta.getResponse().getContentAsString(),
                "$.accessToken"
        );
    }
}
