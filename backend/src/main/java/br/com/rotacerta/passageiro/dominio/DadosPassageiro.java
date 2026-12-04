package br.com.rotacerta.passageiro.dominio;

/**
 * Dados editáveis de um passageiro.
 *
 * @param documento CPF, RG ou outro documento; opcional, mas único quando informado (RN16)
 */
public record DadosPassageiro(String nome, String documento, String telefone) {
}
