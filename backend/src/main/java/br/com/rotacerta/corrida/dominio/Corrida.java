package br.com.rotacerta.corrida.dominio;

import br.com.rotacerta.compartilhado.dominio.Validar;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Uma corrida (entrega) feita dentro de uma jornada.
 *
 * <p>O custo (combustível + desgaste do veículo) é calculado <b>uma única vez</b>, no registro, e guardado
 * junto com os parâmetros usados (snapshot). Só os detalhes (valor recebido, plataforma, observação)
 * podem mudar depois.
 */
public final class Corrida {

    private final UUID id;
    private final UUID entregadorId;
    private final UUID jornadaId;
    private final UUID veiculoId;
    private final Percurso percurso;
    private final ParametrosDeCusto parametros;
    private final CustoCombustivel custo;
    private final BigDecimal custoDesgaste;
    private final Instant registradaEm;
    private DetalhesCorrida detalhes;

    private Corrida(UUID id, UUID entregadorId, UUID jornadaId, UUID veiculoId, Percurso percurso,
                    ParametrosDeCusto parametros, CustoCombustivel custo, BigDecimal custoDesgaste,
                    DetalhesCorrida detalhes, Instant registradaEm) {
        this.id = Validar.obrigatorio(id, "id");
        this.entregadorId = Validar.obrigatorio(entregadorId, "entregador");
        this.jornadaId = Validar.obrigatorio(jornadaId, "jornada");
        this.veiculoId = Validar.obrigatorio(veiculoId, "veículo");
        this.percurso = Validar.obrigatorio(percurso, "percurso");
        this.parametros = Validar.obrigatorio(parametros, "parâmetros de custo");
        this.custo = Validar.obrigatorio(custo, "custo");
        this.custoDesgaste = custoDesgaste == null ? BigDecimal.ZERO.setScale(2) : custoDesgaste;
        this.detalhes = detalhes == null ? DetalhesCorrida.VAZIO : detalhes;
        this.registradaEm = Validar.obrigatorio(registradaEm, "registradaEm");
    }

    /** Registra uma nova corrida calculando o custo de combustível (RN07) e de desgaste (RN17). */
    public static Corrida registrar(UUID entregadorId, UUID jornadaId, UUID veiculoId, Percurso percurso,
                                    ParametrosDeCusto parametros, DetalhesCorrida detalhes, Instant agora) {
        Validar.obrigatorio(percurso, "percurso");
        Validar.obrigatorio(parametros, "parâmetros de custo");
        CustoCombustivel custo = CalculadoraDeCombustivel.calcular(percurso.distanciaKm(), parametros);
        BigDecimal desgaste = CalculadoraDeDesgaste.calcular(percurso.distanciaKm(), parametros.custoDesgastePorKm());
        return new Corrida(UUID.randomUUID(), entregadorId, jornadaId, veiculoId, percurso, parametros, custo,
                desgaste, detalhes, agora);
    }

    /** Recria uma corrida persistida, com o custo gravado. Nunca recalcula (RN08). */
    public static Corrida reconstituir(UUID id, UUID entregadorId, UUID jornadaId, UUID veiculoId, Percurso percurso,
                                       ParametrosDeCusto parametros, CustoCombustivel custo,
                                       BigDecimal custoDesgaste, DetalhesCorrida detalhes, Instant registradaEm) {
        return new Corrida(id, entregadorId, jornadaId, veiculoId, percurso, parametros, custo, custoDesgaste,
                detalhes, registradaEm);
    }

    public void atualizarDetalhes(DetalhesCorrida novosDetalhes) {
        this.detalhes = novosDetalhes == null ? DetalhesCorrida.VAZIO : novosDetalhes;
    }

    /** Valor recebido, ou zero se não informado (RN11). */
    public BigDecimal ganho() {
        return detalhes.valorRecebido() == null ? BigDecimal.ZERO.setScale(2) : detalhes.valorRecebido();
    }

    /** Combustível + desgaste do veículo. */
    public BigDecimal custoTotal() {
        return custo.valor().add(custoDesgaste);
    }

    /** Ganho menos o custo total desta corrida. Não considera as despesas da jornada. */
    public BigDecimal saldo() {
        return ganho().subtract(custoTotal());
    }

    public UUID id() {
        return id;
    }

    public UUID entregadorId() {
        return entregadorId;
    }

    public UUID jornadaId() {
        return jornadaId;
    }

    public UUID veiculoId() {
        return veiculoId;
    }

    public Percurso percurso() {
        return percurso;
    }

    public ParametrosDeCusto parametros() {
        return parametros;
    }

    public CustoCombustivel custo() {
        return custo;
    }

    public BigDecimal custoDesgaste() {
        return custoDesgaste;
    }

    public DetalhesCorrida detalhes() {
        return detalhes;
    }

    public Instant registradaEm() {
        return registradaEm;
    }
}
