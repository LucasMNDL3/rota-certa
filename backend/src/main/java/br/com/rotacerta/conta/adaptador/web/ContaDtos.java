package br.com.rotacerta.conta.adaptador.web;

import br.com.rotacerta.conta.aplicacao.SessaoIniciada;
import br.com.rotacerta.conta.dominio.Administrador;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.UUID;

/** DTOs de entrada e saída do módulo de conta. */
final class ContaDtos {

    private ContaDtos() {
    }

    record LoginRequest(
            @NotBlank(message = "Informe seu e-mail.") String email,
            @NotBlank(message = "Informe sua senha.") String senha) {
    }

    record AdministradorResponse(UUID id, String nome, String email) {

        static AdministradorResponse de(Administrador administrador) {
            return new AdministradorResponse(administrador.id(), administrador.nome(), administrador.email());
        }
    }

    record SessaoResponse(String token, Instant expiraEm, AdministradorResponse administrador) {

        static SessaoResponse de(SessaoIniciada sessao) {
            return new SessaoResponse(sessao.token().valor(), sessao.token().expiraEm(),
                    AdministradorResponse.de(sessao.administrador()));
        }
    }
}
