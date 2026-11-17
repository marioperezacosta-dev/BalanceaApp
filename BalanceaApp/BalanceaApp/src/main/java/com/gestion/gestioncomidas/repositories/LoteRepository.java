package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.Lote;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    Optional<Lote> findByArticuloIdAndCodigoLote(Long articuloId, String codigoLote);

    boolean existsByArticuloId(Long articuloId);

    // Lotes de un artículo, el que caduca antes aparece primero
    List<Lote> findByArticuloIdOrderByFechaCaducidadAsc(Long articuloId);
}
