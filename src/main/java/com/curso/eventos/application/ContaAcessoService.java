
package com.curso.eventos.application;

import com.curso.eventos.domain.ContaAcesso;
import com.curso.eventos.domain.TipoEventoSeguranca;
import com.curso.eventos.domain.Pessoa;
import com.curso.eventos.repository.ContaAcessoRepository;
import com.curso.eventos.repository.PessoaRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.curso.eventos.domain.PerfilAcesso;
import com.curso.eventos.domain.StatusContaAcesso;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.Set;

import java.util.Locale;

@Service
public class ContaAcessoService {

    private final ContaAcessoRepository contas;
    private final PessoaRepository pessoas;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaSegurancaService auditoria;

    public ContaAcessoService(
            ContaAcessoRepository contas,
            PessoaRepository pessoas,
            PasswordEncoder passwordEncoder,
            AuditoriaSegurancaService auditoria) {
        this.contas = contas;
        this.pessoas = pessoas;
        this.passwordEncoder = passwordEncoder;
        this.auditoria = auditoria;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso cadastrar(Long pessoaId, String login, String senha) {
        if (pessoaId == null) {
            throw new IllegalArgumentException("Pessoa obrigatoria");
        }

        if (login == null || !login.trim().matches("[A-Za-z0-9._-]{3,80}")) {
            throw new IllegalArgumentException("Login invalido");
        }

        if (senha == null || senha.length() < 12 || senha.length() > 72) {
            throw new IllegalArgumentException(
                    "Senha deve ter entre 12 e 72 caracteres");
        }

        String loginNormalizado = login.trim().toLowerCase(Locale.ROOT);

        if (contas.existsByLoginIgnoreCase(loginNormalizado)) {
            throw new IllegalArgumentException("Login ja cadastrado");
        }

        if (contas.existsByPessoaId(pessoaId)) {
            throw new IllegalArgumentException("Pessoa ja possui conta");
        }

        Pessoa pessoa = pessoas.findById(pessoaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Pessoa nao encontrada"));

        String hash = passwordEncoder.encode(senha);

        ContaAcesso criada = contas.save(
                new ContaAcesso(pessoa, loginNormalizado, hash));

        auditoria.registrar(
                TipoEventoSeguranca.CONTA_CRIADA,
                idAtor(),
                criada.getId(),
                null,
                null
        );

        return criada;
    }

    @Transactional
    public void alterarSenha(Long contaId, String senhaAtual, String novaSenha) {
        if (contaId == null) {
            throw new IllegalArgumentException("Conta obrigatoria");
        }

        if (novaSenha == null || novaSenha.length() < 12 || novaSenha.length() > 72) {
            throw new IllegalArgumentException(
                    "Nova senha deve ter entre 12 e 72 caracteres");
        }

        ContaAcesso conta = contas.findById(contaId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Conta nao encontrada"));

        if (senhaAtual == null ||
                !passwordEncoder.matches(senhaAtual, conta.getSenhaHash())) {
            throw new IllegalArgumentException("Senha atual invalida");
        }

        if (passwordEncoder.matches(novaSenha, conta.getSenhaHash())) {
            throw new IllegalArgumentException("Nova senha deve ser diferente");
        }

        conta.alterarSenha(passwordEncoder.encode(novaSenha));

        auditoria.registrar(
                TipoEventoSeguranca.SENHA_ALTERADA,
                conta.getId(),
                conta.getId(),
                null,
                null
        );
    }

    @Transactional(readOnly = true)
    public ContaAcesso buscarPorId(Long id) {
        return contas.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Conta nao encontrada"));
    }

    @Transactional(readOnly = true)
    public ContaAcesso buscarPorLogin(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login obrigatorio");
        }

        String normalizado = login.trim().toLowerCase(Locale.ROOT);

        return contas.findByLoginIgnoreCase(normalizado)
                .orElseThrow(() ->
                        new IllegalArgumentException("Conta nao encontrada"));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso bloquear(Long id) {
        ContaAcesso conta = buscarPorId(id);

        String loginAutenticado = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        if (conta.getLogin().equalsIgnoreCase(loginAutenticado)) {
            throw new IllegalArgumentException(
                    "O administrador nao pode bloquear a propria conta");
        }

        if (conta.getStatus() == StatusContaAcesso.ATIVA
                && conta.getPerfis().contains(PerfilAcesso.ADMINISTRADOR)
                && contas.contarPorStatusEPerfil(
                StatusContaAcesso.ATIVA,
                PerfilAcesso.ADMINISTRADOR
        ) <= 1) {

            throw new IllegalArgumentException(
                    "O sistema deve manter ao menos um administrador ativo");
        }

        conta.bloquear();

        auditoria.registrar(
                TipoEventoSeguranca.STATUS_ALTERADO,
                idAtor(),
                conta.getId(),
                null,
                null
        );

        return conta;
    }

    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso ativar(Long id) {
        ContaAcesso conta = buscarPorId(id);
        conta.ativar();

        auditoria.registrar(
                TipoEventoSeguranca.STATUS_ALTERADO,
                idAtor(),
                conta.getId(),
                null,
                null
        );

        return conta;
    }


    @Transactional
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ContaAcesso alterarPerfis(Long id, Set<PerfilAcesso> novosPerfis) {
        if (novosPerfis == null || novosPerfis.isEmpty()
                || novosPerfis.stream().anyMatch(java.util.Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Informe ao menos um perfil valido");
        }

        ContaAcesso conta = buscarPorId(id);

        boolean removeAdministrador =
                conta.getPerfis().contains(PerfilAcesso.ADMINISTRADOR)
                        && !novosPerfis.contains(PerfilAcesso.ADMINISTRADOR);

        if (removeAdministrador) {
            String loginAutenticado = SecurityContextHolder
                    .getContext()
                    .getAuthentication()
                    .getName();

            if (conta.getLogin().equalsIgnoreCase(loginAutenticado)) {
                throw new IllegalArgumentException(
                        "O administrador nao pode remover o proprio perfil administrativo");
            }

            if (conta.getStatus() == StatusContaAcesso.ATIVA
                    && contas.contarPorStatusEPerfil(
                    StatusContaAcesso.ATIVA,
                    PerfilAcesso.ADMINISTRADOR
            ) <= 1) {
                throw new IllegalArgumentException(
                        "O sistema deve manter ao menos um administrador ativo");
            }
        }

        conta.substituirPerfis(novosPerfis);

        auditoria.registrar(
                TipoEventoSeguranca.PERFIS_ALTERADOS,
                idAtor(),
                conta.getId(),
                null,
                null
        );

        return conta;
    }


    private Long idAtor() {
        var autenticacao = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (autenticacao == null || !autenticacao.isAuthenticated()) {
            return null;
        }

        return contas.findByLoginIgnoreCase(autenticacao.getName())
                .map(ContaAcesso::getId)
                .orElse(null);
    }

}
