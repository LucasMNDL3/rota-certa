package br.com.rotacerta.viagem.adaptador.persistencia;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface ViagemJpaRepository extends JpaRepository<ViagemEntity, UUID> {

    /** Saída antes do fim e retorno depois do início: a viagem tem algum instante no intervalo. */
    @Query("""
            select v from ViagemEntity v
            where v.saida < :fim and v.retorno > :inicio
              and (:incluirCanceladas = true or v.cancelada = false)
            order by v.saida""")
    List<ViagemEntity> queCruzam(@Param("inicio") Instant inicio, @Param("fim") Instant fim,
                                 @Param("incluirCanceladas") boolean incluirCanceladas);

    @Query("""
            select v from ViagemEntity v
            where v.motoristaId = :motoristaId and v.cancelada = false
              and v.saida < :fim and v.retorno > :inicio
            order by v.saida""")
    List<ViagemEntity> ativasDoMotoristaQueCruzam(@Param("motoristaId") UUID motoristaId,
                                                  @Param("inicio") Instant inicio, @Param("fim") Instant fim);

    boolean existsByPortariaAndIdNot(String portaria, UUID id);

    /** Portarias só com números; as outras (75/2026, OT-75) não entram na sequência. */
    @Query(value = """
            select max(cast(portaria as bigint)) from viagem
            where portaria ~ '^[0-9]+$' and length(portaria) <= 15""", nativeQuery = true)
    Long maiorPortariaNumerica();

    /**
     * Quantas viagens não canceladas cada motorista fez em cada veículo, saindo desde o instante,
     * e a saída mais recente: [motoristaId, veiculoId, viagens, ultimaSaida].
     */
    @Query("""
            select v.motoristaId, v.veiculoId, count(v), max(v.saida) from ViagemEntity v
            where v.cancelada = false and v.saida >= :desde
            group by v.motoristaId, v.veiculoId""")
    List<Object[]> usoDeVeiculosDesde(@Param("desde") Instant desde);
}
