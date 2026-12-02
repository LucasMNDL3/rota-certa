package br.com.rotacerta.mapa.adaptador.web;

import br.com.rotacerta.mapa.aplicacao.ServicoDeRotas;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Expõe o provedor de mapas ao frontend, sem revelar a chave da API (RNF03). */
@RestController
@RequestMapping("/api/mapa")
@Tag(name = "Mapa", description = "Autocomplete de endereços e informações do provedor de mapas")
class MapaController {

    private final ServicoDeRotas servico;

    MapaController(ServicoDeRotas servico) {
        this.servico = servico;
    }

    @GetMapping("/sugestoes")
    @Operation(summary = "Sugere endereços enquanto o usuário digita", description = "Exige ao menos 3 caracteres.")
    List<SugestaoResponse> sugerir(@RequestParam String texto) {
        return servico.sugerir(texto).stream().map(SugestaoResponse::de).toList();
    }

    @GetMapping("/provedor")
    @Operation(summary = "Informa qual provedor de mapas está ativo")
    ProvedorResponse provedor() {
        return new ProvedorResponse(servico.nomeDoProvedor(), servico.provedorSimulado());
    }

    record SugestaoResponse(String endereco, double latitude, double longitude) {

        static SugestaoResponse de(LocalEncontrado local) {
            return new SugestaoResponse(local.endereco(), local.coordenada().latitude(), local.coordenada().longitude());
        }
    }

    record ProvedorResponse(String nome, boolean simulado) {
    }
}
