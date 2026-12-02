package br.com.rotacerta.conta.adaptador.web;

import br.com.rotacerta.compartilhado.seguranca.IdEntregador;
import br.com.rotacerta.conta.adaptador.web.ContaDtos.EntregadorResponse;
import br.com.rotacerta.conta.aplicacao.ContaServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/conta")
@Tag(name = "Conta", description = "Dados do entregador autenticado")
class ContaController {

    private final ContaServico contaServico;

    ContaController(ContaServico contaServico) {
        this.contaServico = contaServico;
    }

    @GetMapping
    @Operation(summary = "Retorna os dados do entregador dono do token")
    EntregadorResponse minhaConta(@IdEntregador UUID entregadorId) {
        return EntregadorResponse.de(contaServico.buscar(entregadorId));
    }
}
