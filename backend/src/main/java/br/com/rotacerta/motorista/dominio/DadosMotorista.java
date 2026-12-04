package br.com.rotacerta.motorista.dominio;

import br.com.rotacerta.veiculo.dominio.CategoriaCnh;
import java.time.LocalDate;

/** Dados editáveis de um motorista. */
public record DadosMotorista(String nome, String telefone, CategoriaCnh categoriaCnh, LocalDate validadeCnh) {
}
