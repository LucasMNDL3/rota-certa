package br.com.rotacerta.conta.adaptador.web;

import br.com.rotacerta.conta.adaptador.web.ContaDtos.LoginRequest;
import br.com.rotacerta.conta.adaptador.web.ContaDtos.SessaoResponse;
import br.com.rotacerta.conta.aplicacao.ContaServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login do administrador (rota pública)")
@SecurityRequirements
class AutenticacaoController {

    private final ContaServico contaServico;

    AutenticacaoController(ContaServico contaServico) {
        this.contaServico = contaServico;
    }

    @PostMapping("/login")
    @Operation(summary = "Autentica o administrador e devolve um token de acesso")
    SessaoResponse login(@Valid @RequestBody LoginRequest requisicao) {
        return SessaoResponse.de(contaServico.autenticar(requisicao.email(), requisicao.senha()));
    }
}
