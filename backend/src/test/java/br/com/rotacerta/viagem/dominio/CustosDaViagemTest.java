package br.com.rotacerta.viagem.dominio;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CustosDaViagemTest {

    @Test
    void somaCombustivelDesgasteEDespesasEDivideParaKmEPassageiro() {
        Viagem viagem = ViagemTest.viagem(List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));
        List<Despesa> despesas = List.of(
                Despesa.registrar(viagem.id(), new DadosDespesa(CategoriaDespesa.ALIMENTACAO, null, new BigDecimal("45")),
                        Instant.now()),
                Despesa.registrar(viagem.id(), new DadosDespesa(CategoriaDespesa.PEDAGIO, null, new BigDecimal("12.30")),
                        Instant.now()));

        CustosDaViagem custos = CustosDaViagem.de(viagem, despesas);

        // 72,00 + 66,00 + 57,30 = 195,30 ÷ 120 km = 1,63 | ÷ 3 passageiros = 65,10
        assertThat(custos.despesas()).isEqualByComparingTo("57.30");
        assertThat(custos.total()).isEqualByComparingTo("195.30");
        assertThat(custos.custoPorKm()).isEqualByComparingTo("1.63");
        assertThat(custos.custoPorPassageiro()).isEqualByComparingTo("65.10");
    }

    @Test
    void semPassageirosNaoTemCustoPorPassageiro() {
        assertThat(CustosDaViagem.de(ViagemTest.viagem(List.of()), List.of()).custoPorPassageiro()).isNull();
    }
}
