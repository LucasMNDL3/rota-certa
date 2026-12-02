package br.com.rotacerta.despesa.dominio;

import java.math.BigDecimal;

public record DadosDespesa(CategoriaDespesa categoria, String descricao, BigDecimal valor) {
}
