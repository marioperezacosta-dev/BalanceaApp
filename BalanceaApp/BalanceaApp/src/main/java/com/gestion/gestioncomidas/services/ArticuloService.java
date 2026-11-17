package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.repositories.ArticuloRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ArticuloService {

    private final ArticuloRepository articuloRepository;
    private final com.gestion.gestioncomidas.repositories.PlatoRepository platoRepository;
    private final com.gestion.gestioncomidas.repositories.LoteRepository loteRepository;
    private final com.gestion.gestioncomidas.repositories.LineaElaboracionRepository lineaRepository;

    public Articulo crear(Articulo articulo) {
        if (articulo.getCodigo() == null || articulo.getCodigo().isBlank()) {
            throw new IllegalArgumentException("El código es obligatorio");
        }
        if (articulo.getNombre() == null || articulo.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (articulo.getUnidad() == null || articulo.getUnidad().isBlank()) {
            throw new IllegalArgumentException("La unidad es obligatoria (kg, l, ud...)");
        }
        if (articuloRepository.existsByCodigo(articulo.getCodigo())) {
            throw new IllegalArgumentException("Ya existe un artículo con el código " + articulo.getCodigo());
        }

        // Nos aseguramos de que se cree uno nuevo aunque el cliente envíe un id
        articulo.setId(null);
        return articuloRepository.save(articulo);
    }

    public List<Articulo> listar() {
        return articuloRepository.findAll();
    }

    public Articulo buscarPorId(Long id) {
        Optional<Articulo> articulo = articuloRepository.findById(id);
        if (articulo.isEmpty()) {
            throw new IllegalArgumentException("No existe el artículo con id " + id);
        }
        return articulo.get();
    }

    public Articulo actualizar(Long id, String codigo, String nombre, String unidad) {
        if (codigo == null || codigo.isBlank() || nombre == null || nombre.isBlank()
                || unidad == null || unidad.isBlank()) {
            throw new IllegalArgumentException("Código, nombre y unidad son obligatorios");
        }
        Articulo articulo = buscarPorId(id);
        if (articuloRepository.existsByCodigoAndIdNot(codigo.trim(), id)) {
            throw new IllegalArgumentException("Ya existe un artículo con el código " + codigo.trim());
        }
        articulo.setCodigo(codigo.trim());
        articulo.setNombre(nombre.trim());
        articulo.setUnidad(unidad.trim());
        return articuloRepository.save(articulo);
    }

    public void eliminar(Long id) {
        Articulo articulo = buscarPorId(id);
        if (lineaRepository.existsByArticuloId(id)) {
            throw new IllegalArgumentException("No se puede borrar " + articulo.getNombre() + ": está en elaboraciones registradas");
        }
        if (platoRepository.existsByIngredientesId(id)) {
            throw new IllegalArgumentException("No se puede borrar " + articulo.getNombre() + ": es ingrediente de algún plato");
        }
        if (loteRepository.existsByArticuloId(id)) {
            throw new IllegalArgumentException("No se puede borrar " + articulo.getNombre() + ": tiene lotes. Bórralos antes");
        }
        articuloRepository.delete(articulo);
    }

    public void actualizarPrecio(Long id, java.math.BigDecimal precio) {
        Articulo articulo = buscarPorId(id);
        if (precio != null && precio.signum() < 0) {
            throw new IllegalArgumentException("El precio no puede ser negativo");
        }
        articulo.setPrecioCosto(precio);
        articuloRepository.save(articulo);
    }
}
