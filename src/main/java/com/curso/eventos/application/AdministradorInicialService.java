
package com.curso.eventos.application;

import com.curso.eventos.config.AdministradorInicialProperties;
import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.PerfilAcesso;
import com.curso.eventos.domain.Pessoa;
import com.curso.eventos.domain.StatusContaAcesso;
import com.curso.eventos.repository.ContaAcessoRepository;
import com.curso.eventos.repository.PessoaRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Optional;

@Service
public class AdministradorInicialService {

    private final ContaAcessoRepository contas;
    private final PessoaRepository pessoas;
    private final PasswordEncoder passwordEncoder;

    public AdministradorInicialService(
            ContaAcessoRepository contas,
            PessoaRepository pessoas,
            PasswordEncoder passwordEncoder) {
        this.contas = contas;
        this.pessoas = pessoas;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Optional<ContaAcesso> criarSeNecessario(
            AdministradorInicialProperties properties) {

        long administradoresAtivos = contas.contarPorStatusEPerfil(
                StatusContaAcesso.ATIVA,
                PerfilAcesso.ADMINISTRADOR
        );

        if (administradoresAtivos > 0) {
            return Optional.empty();
        }

        String nome = obrigatorio(properties.nome(), "Nome");
        String email = obrigatorio(properties.email(), "Email")
                .toLowerCase(Locale.ROOT);
        String cpf = obrigatorio(properties.cpf(), "CPF");
        String login = obrigatorio(properties.login(), "Login")
                .toLowerCase(Locale.ROOT);

        String senha = properties.senha();

        if (senha == null || senha.length() < 12 || senha.length() > 72) {
            throw new IllegalArgumentException(
                    "A senha inicial deve ter entre 12 e 72 caracteres");
        }

        if (!login.matches("[A-Za-z0-9._-]{3,80}")) {
            throw new IllegalArgumentException("Login inicial invalido");
        }

        if (contas.existsByLoginIgnoreCase(login)) {
            throw new IllegalArgumentException(
                    "Login inicial ja cadastrado");
        }

        if (pessoas.existsByCpf(cpf)) {
            throw new IllegalArgumentException(
                    "CPF inicial ja cadastrado");
        }

        if (pessoas.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email inicial ja cadastrado");
        }

        Pessoa pessoa = pessoas.save(
                new Pessoa(nome, email, cpf)
        );

        ContaAcesso conta = new ContaAcesso(
                pessoa,
                login,
                passwordEncoder.encode(senha)
        );

        conta.concederPerfil(PerfilAcesso.ADMINISTRADOR);

        return Optional.of(contas.save(conta));
    }

    private String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                    campo + " inicial obrigatorio");
        }

        return valor.trim();
    }
}
