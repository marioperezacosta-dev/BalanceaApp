package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.CambioLote;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CambioLoteRepository extends JpaRepository<CambioLote, Long> {

    List<CambioLote> findTop50ByOrderByFechaHoraDesc();
}
