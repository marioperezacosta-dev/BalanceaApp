package com.gestion.gestioncomidas.repositories;

import com.gestion.gestioncomidas.model.Plato;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatoRepository extends JpaRepository<Plato, Long> {

    boolean existsByNombre(String nombre);

    boolean existsByNombreAndIdNot(String nombre, Long id);

    boolean existsByIngredientesId(Long articuloId);

    List<Plato> findAllByOrderByNombreAsc();
}
