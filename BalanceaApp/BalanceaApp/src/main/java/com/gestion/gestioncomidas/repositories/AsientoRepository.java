package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.Asiento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AsientoRepository extends JpaRepository<Asiento, Long> {

    List<Asiento> findAllByOrderByFechaAscIdAsc();
}
