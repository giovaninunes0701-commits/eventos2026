
package com.curso.eventos.api.dto;

import com.curso.eventos.domain.PerfilAcesso;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record PerfisContaAcessoRequest(
        @NotEmpty(message = "Informe ao menos um perfil")
        Set<PerfilAcesso> perfis
) {
}
