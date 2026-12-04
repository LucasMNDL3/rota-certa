package br.com.rotacerta.motorista.adaptador.persistencia;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface AfastamentoJpaRepository extends JpaRepository<AfastamentoEntity, UUID> {

    List<AfastamentoEntity> findByMotoristaIdOrderByInicioDesc(UUID motoristaId);

    /** inicio <= ate e fim >= de: o afastamento tem algum dia no intervalo. */
    List<AfastamentoEntity> findByInicioLessThanEqualAndFimGreaterThanEqualOrderByInicioAsc(LocalDate ate, LocalDate de);

    List<AfastamentoEntity> findByMotoristaIdAndInicioLessThanEqualAndFimGreaterThanEqualOrderByInicioAsc(
            UUID motoristaId, LocalDate ate, LocalDate de);
}
