package br.com.rotacerta.conta.adaptador;

import br.com.rotacerta.conta.aplicacao.ContaServico;
import br.com.rotacerta.conta.dominio.Administrador;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.stereotype.Component;

/**
 * Cria ou atualiza o administrador na inicialização, a partir de {@code ADMIN_NOME}, {@code ADMIN_EMAIL}
 * e {@code ADMIN_SENHA}. Não existe cadastro pela API (ADR 0012).
 */
@Component
class AdministradorInicial implements ApplicationRunner {

    static final String SENHA_PADRAO = "rotacerta123";

    private static final Logger log = LoggerFactory.getLogger(AdministradorInicial.class);

    private final ContaServico contaServico;
    private final PropriedadesAdministrador propriedades;

    AdministradorInicial(ContaServico contaServico, PropriedadesAdministrador propriedades) {
        this.contaServico = contaServico;
        this.propriedades = propriedades;
    }

    @Override
    public void run(ApplicationArguments argumentos) {
        Administrador administrador = contaServico.garantirAdministrador(
                propriedades.nome(), propriedades.email(), propriedades.senha());
        log.info("Administrador do sistema: {}", administrador.email());
        if (SENHA_PADRAO.equals(propriedades.senha())) {
            log.warn("O administrador está com a senha padrão. Defina ADMIN_SENHA antes de publicar o sistema.");
        }
    }

    @ConfigurationProperties(prefix = "rotacerta.admin")
    record PropriedadesAdministrador(
            @DefaultValue("Administrador") String nome,
            @DefaultValue("admin@rotacerta.local") String email,
            @DefaultValue(SENHA_PADRAO) String senha) {
    }
}
