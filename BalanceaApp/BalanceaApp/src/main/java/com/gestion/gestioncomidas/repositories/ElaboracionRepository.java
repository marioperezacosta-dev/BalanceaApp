package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.Elaboracion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ElaboracionRepository extends JpaRepository<Elaboracion, Long> {

    boolean existsByPlatoId(Long platoId);
}
