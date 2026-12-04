package br.com.rotacerta.mapa.aplicacao;

import br.com.rotacerta.compartilhado.dominio.RegraDeNegocioException;
import br.com.rotacerta.mapa.aplicacao.porta.ProvedorDeMapas;
import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trajeto;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/** Casos de uso de mapas: calcular o trajeto de uma viagem (RF08) e sugerir endereços (RF09). */
@Service
public class ServicoDeRotas {

    public static final String CACHE_TRAJETOS = "trajetos";

    /** Saída + até 10 destinos (RN17). */
    static final int MAXIMO_PARADAS = 11;
    static final int MINIMO_CARACTERES_SUGESTAO = 3;
    static final int LIMITE_SUGESTOES = 5;

    private final ProvedorDeMapas provedor;

    public ServicoDeRotas(ProvedorDeMapas provedor) {
        this.provedor = provedor;
    }

    /**
     * Geocodifica os endereços e calcula a rota passando por eles na ordem dada.
     * O resultado fica em cache: calcular e depois salvar a mesma viagem consome a cota da API uma vez só.
     *
     * @param enderecos      local de saída seguido dos destinos
     * @param voltarAoInicio inclui a volta do último destino ao local de saída
     */
    @Cacheable(cacheNames = CACHE_TRAJETOS,
            key = "T(br.com.rotacerta.mapa.aplicacao.ServicoDeRotas).chaveDoCache(#enderecos, #voltarAoInicio, #perfil)")
    public Trajeto calcular(List<String> enderecos, boolean voltarAoInicio, PerfilDeRota perfil) {
        if (enderecos == null || enderecos.size() < 2) {
            throw new RegraDeNegocioException("Informe o local de saída e pelo menos um destino.");
        }
        if (enderecos.size() > MAXIMO_PARADAS) {
            throw new RegraDeNegocioException("Uma viagem tem no máximo " + (MAXIMO_PARADAS - 1) + " destinos.");
        }

        List<LocalEncontrado> locais = enderecos.stream().map(this::geocodificar).toList();
        List<Coordenada> pontos = new ArrayList<>(locais.stream().map(LocalEncontrado::coordenada).toList());
        if (voltarAoInicio) {
            pontos.add(pontos.get(0));
        }
        List<Coordenada> semRepeticao = semPontosSeguidosIguais(pontos);
        if (semRepeticao.size() < 2) {
            throw new RegraDeNegocioException("A saída e os destinos apontam para o mesmo local.");
        }

        Trecho trecho = provedor.rotear(semRepeticao, perfil);
        Trajeto trajeto = Trajeto.de(locais, trecho);
        if (trajeto.distanciaKm().signum() <= 0) {
            throw new RegraDeNegocioException("A rota entre os endereços tem distância zero.");
        }
        return trajeto;
    }

    /** Chave do cache: endereços sem diferença de maiúsculas e espaços nas pontas, a volta e o perfil. */
    public static String chaveDoCache(List<String> enderecos, boolean voltarAoInicio, PerfilDeRota perfil) {
        String paradas = enderecos == null ? "" : enderecos.stream()
                .map(endereco -> endereco == null ? "" : endereco.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining("|"));
        return paradas + "|volta=" + voltarAoInicio + "|" + perfil;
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
            throw new RegraDeNegocioException("Preencha o local de saída e todos os destinos.");
        }
        return provedor.geocodificar(endereco.strip())
                .orElseThrow(() -> EnderecoNaoEncontradoException.para(endereco.strip()));
    }

    private static List<Coordenada> semPontosSeguidosIguais(List<Coordenada> pontos) {
        List<Coordenada> resultado = new ArrayList<>();
        for (Coordenada ponto : pontos) {
            if (resultado.isEmpty() || !resultado.get(resultado.size() - 1).equals(ponto)) {
                resultado.add(ponto);
            }
        }
        return resultado;
    }
}
