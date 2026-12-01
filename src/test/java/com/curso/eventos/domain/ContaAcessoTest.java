
package com.curso.eventos.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ContaAcessoTest {

    @Test
    void deveCriarContaAtivaComLoginNormalizadoEPerfilOperador() {
        ContaAcesso conta = new ContaAcesso(
                novaPessoa(),
                "  OPERADOR.TESTE  ",
                "{bcrypt}hash-de-teste"
        );

        assertEquals("operador.teste", conta.getLogin());
        assertEquals(StatusContaAcesso.ATIVA, conta.getStatus());
        assertEquals(
                Set.of(PerfilAcesso.OPERADOR),
                conta.getPerfis()
        );
        assertTrue(conta.podeAutenticar());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void naoDeveAceitarLoginNuloOuEmBranco(String login) {
        assertThrows(
                IllegalArgumentException.class,
                () -> new ContaAcesso(
                        novaPessoa(),
                        login,
                        "{bcrypt}hash"
                )
        );
    }

    @Test
    void deveAlterarSenhaQuandoHashForValido() {
        ContaAcesso conta = novaConta();

        conta.alterarSenha("{bcrypt}novo-hash");

        assertEquals(
                "{bcrypt}novo-hash",
                conta.getSenhaHash()
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> conta.alterarSenha("senha-invalida")
        );
    }

    @Test
    void deveAdministrarPerfisSemPermitirListaVazia() {
        ContaAcesso conta = novaConta();

        conta.concederPerfil(PerfilAcesso.ADMINISTRADOR);
        conta.substituirPerfis(
                Set.of(PerfilAcesso.ADMINISTRADOR)
        );

        assertTrue(conta.getPerfis().contains(PerfilAcesso.ADMINISTRADOR));

        assertFalse(conta.getPerfis().contains(PerfilAcesso.OPERADOR));

        assertThrows(
                IllegalArgumentException.class,
                () -> conta.substituirPerfis(Set.of())
        );
    }

    @Test
    void deveBloquearEReativarConta() {
        ContaAcesso conta = novaConta();

        conta.bloquear();

        assertEquals(
                StatusContaAcesso.BLOQUEADA,
                conta.getStatus()
        );
        assertFalse(conta.podeAutenticar());

        conta.ativar();

        assertEquals(
                StatusContaAcesso.ATIVA,
                conta.getStatus()
        );
        assertTrue(conta.podeAutenticar());
    }


    @Test
    void naoDeveAceitarHashVazioNaAlteracaoDaSenha() {
        ContaAcesso conta = novaConta();

        assertThrows(
                IllegalArgumentException.class,
                () -> conta.alterarSenha("{bcrypt}")
        );
    }

    private ContaAcesso novaConta() {
        return new ContaAcesso(
                novaPessoa(),
                "operador.teste",
                "{bcrypt}hash-de-teste"
        );
    }

    private Pessoa novaPessoa() {
        return new Pessoa(
                "Operador de Teste",
                "operador.teste@example.com",
                "52998224725"
        );
    }
}
