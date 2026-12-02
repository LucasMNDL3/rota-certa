package br.com.rotacerta.conta.adaptador.web;

import br.com.rotacerta.conta.aplicacao.SessaoIniciada;
import br.com.rotacerta.conta.dominio.Entregador;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** DTOs de entrada e saída do módulo de conta. */
final class ContaDtos {

    private ContaDtos() {
    }

    record RegistroRequest(
            @NotBlank(message = "Informe seu nome.") @Size(max = 120) String nome,
            @NotBlank(message = "Informe seu e-mail.") @Email(message = "E-mail inválido.") @Size(max = 160) String email,
            @NotBlank(message = "Informe uma senha.")
            @Size(min = 8, max = 72, message = "A senha deve ter entre 8 e 72 caracteres.") String senha) {
    }

    record LoginRequest(
            @NotBlank(message = "Informe seu e-mail.") String email,
            @NotBlank(message = "Informe sua senha.") String senha) {
    }

    record EntregadorResponse(UUID id, String nome, String email) {

        static EntregadorResponse de(Entregador entregador) {
            return new EntregadorResponse(entregador.id(), entregador.nome(), entregador.email());
        }
    }

    record SessaoResponse(String token, Instant expiraEm, EntregadorResponse entregador) {

        static SessaoResponse de(SessaoIniciada sessao) {
            return new SessaoResponse(sessao.token().valor(), sessao.token().expiraEm(),
                    EntregadorResponse.de(sessao.entregador()));
        }
    }
}
