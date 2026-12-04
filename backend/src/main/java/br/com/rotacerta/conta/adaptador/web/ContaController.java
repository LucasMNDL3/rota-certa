package br.com.rotacerta.conta.adaptador.web;

import br.com.rotacerta.conta.adaptador.web.ContaDtos.AdministradorResponse;
import br.com.rotacerta.conta.aplicacao.ContaServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conta")
@Tag(name = "Conta", description = "Dados do administrador autenticado")
class ContaController {

    private final ContaServico contaServico;

    ContaController(ContaServico contaServico) {
        this.contaServico = contaServico;
    }

    @GetMapping
    @Operation(summary = "Retorna os dados do administrador dono do token")
    AdministradorResponse minhaConta(@AuthenticationPrincipal Jwt token) {
        return AdministradorResponse.de(contaServico.buscar(UUID.fromString(token.getSubject())));
    }
}
