package com.curso.eventos.api;

import com.curso.eventos.application.AuditoriaSegurancaService;
import com.curso.eventos.application.TokenService;
import com.curso.eventos.domain.TipoEventoSeguranca;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditoriaSegurancaApiTest {

    @Autowired MockMvc mvc;
    @Autowired AuditoriaSegurancaService auditoria;
    @Autowired TokenService tokens;

    @Test
    void anonimoNaoPodeConsultarAuditoria() throws Exception {
        mvc.perform(get("/api/auditoria-seguranca"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void operadorNaoPodeConsultarAuditoria() throws Exception {
        mvc.perform(get("/api/auditoria-seguranca")
                .header("Authorization", bearer("OPERADOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void administradorConsultaSemExporHash() throws Exception {
        auditoria.registrar(
                TipoEventoSeguranca.LOGIN_FALHA,
                null,
                null,
                "a".repeat(64),
                "127.0.0.1"
        );

        mvc.perform(get("/api/auditoria-seguranca")
                .header("Authorization", bearer("ADMINISTRADOR"))
                .param("tipo", "LOGIN_FALHA")
                .param("page", "0")
                .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].tipo")
                        .value("LOGIN_FALHA"))
                .andExpect(jsonPath("$.content[0].enderecoOrigem")
                        .value("127.0.0.1"))
                .andExpect(jsonPath("$.content[0].identificadorHash")
                        .doesNotExist());
    }

    @Test
    void rejeitaPaginacaoInvalida() throws Exception {
        mvc.perform(get("/api/auditoria-seguranca")
                .header("Authorization", bearer("ADMINISTRADOR"))
                .param("page", "-1"))
                .andExpect(status().isBadRequest());
    }

    private String bearer(String perfil) {
        Authentication autenticacao =
                UsernamePasswordAuthenticationToken.authenticated(
                        "usuario.auditoria17",
                        null,
                        List.of(new SimpleGrantedAuthority(
                                "ROLE_" + perfil))
                );

        return "Bearer " + tokens.emitir(autenticacao).valor();
    }
}
