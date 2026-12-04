package br.com.rotacerta.mapa.aplicacao.porta;

import br.com.rotacerta.mapa.dominio.Coordenada;
import br.com.rotacerta.mapa.dominio.LocalEncontrado;
import br.com.rotacerta.mapa.dominio.PerfilDeRota;
import br.com.rotacerta.mapa.dominio.Trecho;
import java.util.List;
import java.util.Optional;

/**
 * Porta de saída para serviços de mapas. Nenhuma outra parte do sistema conhece o provedor concreto.
 * Implementações devem lançar {@code ServicoExternoIndisponivelException} quando o provedor falhar,
 * demorar demais ou recusar a chamada (cota, chave inválida). Ver docs/adr/0003.
 */
public interface ProvedorDeMapas {

    /** Nome do provedor, exibido para o usuário (ex.: "OpenRouteService"). */
    String nome();

    /** {@code true} quando os resultados são fictícios e servem só para desenvolvimento. */
    boolean simulado();

    /** Converte um endereço em texto no local mais provável, ou vazio se não encontrar. */
    Optional<LocalEncontrado> geocodificar(String endereco);

    /** Sugestões de endereço para autocomplete. */
    List<LocalEncontrado> sugerir(String texto, int limite);

    /**
     * Calcula a rota pela malha viária passando pelos pontos na ordem dada (pelo menos dois).
     * Lança {@code EnderecoNaoEncontradoException} se não houver rota possível entre os pontos.
     */
    Trecho rotear(List<Coordenada> pontos, PerfilDeRota perfil);
}
