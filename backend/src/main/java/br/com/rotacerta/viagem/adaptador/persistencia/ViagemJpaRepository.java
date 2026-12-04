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
}
