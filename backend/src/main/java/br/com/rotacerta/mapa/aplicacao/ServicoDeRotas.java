package br.com.rotacerta.mapa.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.mapa.aplicacao.porta.ProvedorDeMapas;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/** Casos de uso de mapas: calcular o trajeto entre dois endereços (RF07) e sugerir endereços (RF14). */
@Service
public class ServicoDeRotas {

    public static final String CACHE_TRAJETOS = "trajetos";

    static final int MINIMO_CARACTERES_SUGESTAO = 3;
    static final int LIMITE_SUGESTOES = 5;

    private final ProvedorDeMapas provedor;

    public ServicoDeRotas(ProvedorDeMapas provedor) {
        this.provedor = provedor;
    }

    /**
     * Geocodifica os dois endereços e calcula a rota entre eles.
     * O resultado fica em cache: simular e depois registrar a mesma corrida consome a cota da API uma vez só.
     */
    @Cacheable(cacheNames = CACHE_TRAJETOS,
            key = "#origem?.strip()?.toLowerCase() + '|' + #destino?.strip()?.toLowerCase() + '|' + #perfil")
    public Trajeto calcular(String origem, String destino, PerfilDeRota perfil) {
        LocalEncontrado localOrigem = geocodificar(origem);
        LocalEncontrado localDestino = geocodificar(destino);

        if (localOrigem.coordenada().equals(localDestino.coordenada())) {
            throw new RegraDeNegocioException("Origem e destino apontam para o mesmo local.");
        }

        Trecho trecho = provedor.rotear(localOrigem.coordenada(), localDestino.coordenada(), perfil);
        Trajeto trajeto = Trajeto.de(localOrigem, localDestino, trecho);
        if (trajeto.distanciaKm().signum() <= 0) {
            throw new RegraDeNegocioException("A rota entre os endereços tem distância zero.");
        }
        return trajeto;
    }

    public List<LocalEncontrado> sugerir(String texto) {
        if (texto == null || texto.strip().length() < MINIMO_CARACTERES_SUGESTAO) {
            return List.of();
        }
        return provedor.sugerir(texto.strip(), LIMITE_SUGESTOES);
    }

    public String nomeDoProvedor() {
        return provedor.nome();
    }

    public boolean provedorSimulado() {
        return provedor.simulado();
    }

    private LocalEncontrado geocodificar(String endereco) {
        if (endereco == null || endereco.isBlank()) {
            throw new RegraDeNegocioException("Informe os endereços de origem e destino.");
        }
        return provedor.geocodificar(endereco.strip())
                .orElseThrow(() -> EnderecoNaoEncontradoException.para(endereco.strip()));
    }
}
