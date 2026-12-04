package br.com.rotacerta.relatorio.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.rotacerta.veiculo.dominio.TipoCombustivel;
import br.com.rotacerta.viagem.dominio.CategoriaDespesa;
import br.com.rotacerta.viagem.dominio.DadosDespesa;
import br.com.rotacerta.viagem.dominio.DadosViagem;
import br.com.rotacerta.viagem.dominio.Despesa;
import br.com.rotacerta.viagem.dominio.ParametrosDeCusto;
import br.com.rotacerta.viagem.dominio.Percurso;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ResumoDeCustosTest {

    private static final Instant SAIDA = Instant.parse("2026-12-10T11:00:00Z");

    private static Viagem viagem(String km, int passageiros) {
        List<UUID> ids = Stream.generate(UUID::randomUUID).limit(passageiros).toList();
        return Viagem.agendar(new DadosViagem(UUID.randomUUID(), UUID.randomUUID(), ids, SAIDA,
                        SAIDA.plusSeconds(3600), null),
                Percurso.manual("Garagem", List.of("Anápolis"), true, new BigDecimal(km)),
                new ParametrosDeCusto(TipoCombustivel.GASOLINA, new BigDecimal("6"), new BigDecimal("10"),
                        new BigDecimal("0.30")),
                SAIDA);
    }

    @Test
    void consolidaViagensValidasEDespesasDelas() {
        Viagem a = viagem("100", 2);   // 60,00 + 30,00
        Viagem b = viagem("50", 1);    // 30,00 + 15,00
        Viagem cancelada = viagem("500", 4);
        cancelada.cancelar(null, SAIDA);
        List<Despesa> despesas = List.of(
                Despesa.registrar(a.id(), new DadosDespesa(CategoriaDespesa.ALIMENTACAO, null, new BigDecimal("40")), SAIDA),
                Despesa.registrar(cancelada.id(), new DadosDespesa(CategoriaDespesa.PEDAGIO, null, new BigDecimal("99")), SAIDA));

        ResumoDeCustos resumo = ResumoDeCustos.consolidar(List.of(a, b, cancelada), despesas);

        assertThat(resumo.viagens()).isEqualTo(2);
        assertThat(resumo.km()).isEqualByComparingTo("150.00");
        assertThat(resumo.passageiros()).isEqualTo(3);
        assertThat(resumo.combustivel()).isEqualByComparingTo("90.00");
        assertThat(resumo.desgaste()).isEqualByComparingTo("45.00");
        assertThat(resumo.despesas()).isEqualByComparingTo("40.00");
        assertThat(resumo.total()).isEqualByComparingTo("175.00");
        assertThat(resumo.custoPorKm()).isEqualByComparingTo("1.17");
    }

    @Test
    void semViagensDaZero() {
        ResumoDeCustos resumo = ResumoDeCustos.consolidar(List.of(), List.of());

        assertThat(resumo.total()).isEqualByComparingTo("0");
        assertThat(resumo.custoPorKm()).isEqualByComparingTo("0");
    }
}
