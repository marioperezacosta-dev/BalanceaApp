package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.Cuenta;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CuentaRepository extends JpaRepository<Cuenta, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, Long id);

    Optional<Cuenta> findByCodigo(String codigo);

    List<Cuenta> findAllByOrderByCodigoAsc();
}
