package br.com.rotacerta.viagem.dominio;

import java.math.BigDecimal;

public record DadosDespesa(CategoriaDespesa categoria, String descricao, BigDecimal valor) {
}
