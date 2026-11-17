package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.LineaElaboracion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LineaElaboracionRepository extends JpaRepository<LineaElaboracion, Long> {

    boolean existsByLoteId(Long loteId);

    boolean existsByArticuloId(Long articuloId);

    java.util.List<LineaElaboracion> findByLoteId(Long loteId);
}
