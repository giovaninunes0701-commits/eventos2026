
package com.curso.eventos.config;

import com.curso.eventos.application.AdministradorInicialService;
import com.curso.eventos.domain.ContaAcesso;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@ConditionalOnProperty(
        name = "app.security.initial-admin.enabled",
        havingValue = "true"
)
public class AdministradorInicialRunner implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(AdministradorInicialRunner.class);

    private final AdministradorInicialService service;
    private final AdministradorInicialProperties properties;

    public AdministradorInicialRunner(
            AdministradorInicialService service,
            AdministradorInicialProperties properties) {
        this.service = service;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {

        Optional<ContaAcesso> resultado =
                service.criarSeNecessario(properties);

        if (resultado.isPresent()) {
            log.info(
                    "Administrador inicial criado com sucesso. " +
                            "Desative INITIAL_ADMIN_ENABLED apos esta execucao."
            );
        } else {
            log.info(
                    "Ja existe um administrador ativo. " +
                            "Nenhuma nova conta foi criada."
            );
        }
    }
}
