package br.com.rotacerta.mapa.dominio;

/**
 * Resultado de uma geocodificação.
 *
 * @param endereco   endereço como o provedor entendeu, para o entregador conferir antes de salvar
 * @param coordenada posição do endereço
 */
public record LocalEncontrado(String endereco, Coordenada coordenada) {
}
