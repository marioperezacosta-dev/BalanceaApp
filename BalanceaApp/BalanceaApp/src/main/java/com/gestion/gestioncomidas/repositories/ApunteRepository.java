package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.Apunte;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApunteRepository extends JpaRepository<Apunte, Long> {

    boolean existsByCuentaId(Long cuentaId);
}
