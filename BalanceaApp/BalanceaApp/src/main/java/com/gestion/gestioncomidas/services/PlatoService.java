package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.model.Plato;
import com.gestion.gestioncomidas.repositories.PlatoRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlatoService {

    private final PlatoRepository platoRepository;
    private final ArticuloService articuloService;
    private final com.gestion.gestioncomidas.repositories.ElaboracionRepository elaboracionRepository;

    public Plato crear(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del plato es obligatorio");
        }
        if (platoRepository.existsByNombre(nombre.trim())) {
            throw new IllegalArgumentException("Ya existe el plato " + nombre.trim());
        }
        Plato plato = new Plato();
        plato.setNombre(nombre.trim());
        return platoRepository.save(plato);
    }

    public List<Plato> listar() {
        return platoRepository.findAllByOrderByNombreAsc();
    }

    public Plato buscarPorId(Long id) {
        Optional<Plato> plato = platoRepository.findById(id);
        if (plato.isEmpty()) {
            throw new IllegalArgumentException("No existe el plato con id " + id);
        }
        return plato.get();
    }

    @Transactional
    public void anadirIngrediente(Long platoId, Long articuloId) {
        Plato plato = buscarPorId(platoId);
        Articulo articulo = articuloService.buscarPorId(articuloId);
        for (Articulo existente : plato.getIngredientes()) {
            if (existente.getId().equals(articulo.getId())) {
                throw new IllegalArgumentException(articulo.getNombre() + " ya es ingrediente de " + plato.getNombre());
            }
        }
        plato.getIngredientes().add(articulo);
        platoRepository.save(plato);
    }

    @Transactional
    public void quitarIngrediente(Long platoId, Long articuloId) {
        Plato plato = buscarPorId(platoId);
        Articulo aQuitar = null;
        for (Articulo existente : plato.getIngredientes()) {
            if (existente.getId().equals(articuloId)) {
                aQuitar = existente;
            }
        }
        if (aQuitar != null) {
            plato.getIngredientes().remove(aQuitar);
            platoRepository.save(plato);
        }
    }

    @Transactional
    public void renombrar(Long id, String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del plato es obligatorio");
        }
        Plato plato = buscarPorId(id);
        if (platoRepository.existsByNombreAndIdNot(nombre.trim(), id)) {
            throw new IllegalArgumentException("Ya existe el plato " + nombre.trim());
        }
        plato.setNombre(nombre.trim());
        platoRepository.save(plato);
    }

    @Transactional
    public void eliminar(Long id) {
        Plato plato = buscarPorId(id);
        if (elaboracionRepository.existsByPlatoId(id)) {
            throw new IllegalArgumentException("No se puede borrar " + plato.getNombre()
                    + ": tiene elaboraciones registradas. Bórralas antes en Trazabilidad");
        }
        platoRepository.delete(plato);
    }

    @Transactional
    public void cambiarCantidad(Long platoId, Long articuloId, java.math.BigDecimal cantidad) {
        if (cantidad == null || cantidad.signum() < 0) {
            throw new IllegalArgumentException("Las unidades no pueden estar vacías ni ser negativas");
        }
        Plato plato = buscarPorId(platoId);
        plato.getCantidades().put(articuloId, cantidad);
        platoRepository.save(plato);
    }

    public java.math.BigDecimal costeTotal(Plato plato) {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO;
        for (Articulo a : plato.getIngredientes()) {
            java.math.BigDecimal uds = plato.getCantidades().getOrDefault(a.getId(), java.math.BigDecimal.ONE);
            java.math.BigDecimal precio = a.getPrecioCosto() == null ? java.math.BigDecimal.ZERO : a.getPrecioCosto();
            total = total.add(uds.multiply(precio));
        }
        return total;
    }
}
