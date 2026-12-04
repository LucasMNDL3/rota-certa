package br.com.rotacerta.viagem.aplicacao;

import br.com.rotacerta.motorista.dominio.Motorista;
import br.com.rotacerta.passageiro.dominio.Passageiro;
import br.com.rotacerta.veiculo.dominio.Veiculo;
import br.com.rotacerta.viagem.dominio.CustosDaViagem;
import br.com.rotacerta.viagem.dominio.Despesa;
import br.com.rotacerta.viagem.dominio.SituacaoViagem;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.util.List;

/** A viagem com tudo o que a página dela mostra (RF14): veículo, motorista, passageiros, despesas e custos. */
public record ViagemDetalhada(Viagem viagem, SituacaoViagem situacao, Veiculo veiculo, Motorista motorista,
                              List<Passageiro> passageiros, List<Despesa> despesas, CustosDaViagem custos) {
}
