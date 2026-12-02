package br.com.rotacerta.compartilhado.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Validações reutilizadas pelas entidades de domínio.
 *
 * <p>Os DTOs da camada web já validam a entrada com Bean Validation, mas o domínio
 * não confia nisso: as entidades se protegem sozinhas, independente de quem as cria.
 */
public final class Validar {

    private Validar() {
    }

    public static <T> T obrigatorio(T valor, String campo) {
        if (valor == null) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" é obrigatório.");
        }
        return valor;
    }

    /** Remove espaços das pontas e exige conteúdo. */
    public static String textoObrigatorio(String valor, String campo, int tamanhoMaximo) {
        String normalizado = textoOpcional(valor, campo, tamanhoMaximo);
        if (normalizado == null) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" é obrigatório.");
        }
        return normalizado;
    }

    /** Remove espaços das pontas e transforma texto vazio em {@code null}. */
    public static String textoOpcional(String valor, String campo, int tamanhoMaximo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String normalizado = valor.strip();
        if (normalizado.length() > tamanhoMaximo) {
            throw new RegraDeNegocioException(
                    "O campo \"" + campo + "\" aceita no máximo " + tamanhoMaximo + " caracteres.");
        }
        return normalizado;
    }

    /** Exige valor no intervalo (minimoExclusivo, maximoInclusivo] e aplica a escala informada. */
    public static BigDecimal positivo(BigDecimal valor, String campo, BigDecimal maximo, int escala) {
        obrigatorio(valor, campo);
        if (valor.signum() <= 0) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" deve ser maior que zero.");
        }
        if (valor.compareTo(maximo) > 0) {
            throw new RegraDeNegocioException(
                    "O campo \"" + campo + "\" deve ser no máximo " + maximo.toPlainString() + ".");
        }
        return valor.setScale(escala, RoundingMode.HALF_UP);
    }

    /** Aceita {@code null}; quando informado, exige valor no intervalo [0, maximo]. */
    public static BigDecimal naoNegativoOpcional(BigDecimal valor, String campo, BigDecimal maximo, int escala) {
        if (valor == null) {
            return null;
        }
        if (valor.signum() < 0) {
            throw new RegraDeNegocioException("O campo \"" + campo + "\" não pode ser negativo.");
        }
        if (valor.compareTo(maximo) > 0) {
            throw new RegraDeNegocioException(
                    "O campo \"" + campo + "\" deve ser no máximo " + maximo.toPlainString() + ".");
        }
        return valor.setScale(escala, RoundingMode.HALF_UP);
    }
}
