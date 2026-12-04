package br.com.rotacerta.viagem.adaptador.persistencia;

import br.com.rotacerta.compartilhado.dominio.Periodo;
import br.com.rotacerta.motorista.aplicacao.porta.ViagensDoMotorista;
import br.com.rotacerta.veiculo.aplicacao.VeiculoServico;
import br.com.rotacerta.viagem.dominio.Viagem;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Implementa a porta {@link ViagensDoMotorista} do módulo de motoristas. Assim o módulo de motoristas
 * consulta viagens sem depender do módulo de viagens (que já depende dele).
 */
@Component
class ViagensDoMotoristaAdaptador implements ViagensDoMotorista {

    private final ViagemJpaRepository jpa;
    private final VeiculoServico veiculoServico;

    ViagensDoMotoristaAdaptador(ViagemJpaRepository jpa, VeiculoServico veiculoServico) {
        this.jpa = jpa;
        this.veiculoServico = veiculoServico;
    }

    @Override
    public List<ViagemMarcada> marcadasNoPeriodo(UUID motoristaId, Periodo periodo) {
        return jpa.ativasDoMotoristaQueCruzam(motoristaId, periodo.inicio(), periodo.fim()).stream()
                .map(ViagemEntity::paraDominio)
                .map(this::resumir)
                .toList();
    }

    @Override
    public List<UsoDeVeiculo> usoDeVeiculosDesde(Instant desde) {
        return jpa.usoDeVeiculosDesde(desde).stream()
                .map(linha -> new UsoDeVeiculo((UUID) linha[0], (UUID) linha[1], ((Number) linha[2]).longValue(),
                        (Instant) linha[3]))
                .toList();
    }

    private ViagemMarcada resumir(Viagem viagem) {
        return new ViagemMarcada(viagem.id(), veiculoServico.buscar(viagem.veiculoId()).prefixo(),
                viagem.percurso().descreverDestinos(), viagem.saida(), viagem.retorno());
    }
}
