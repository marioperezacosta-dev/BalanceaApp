package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.dto.EntradaLoteRequest;
import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.model.Lote;
import com.gestion.gestioncomidas.repositories.LoteRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LoteService {

    private final LoteRepository loteRepository;
    private final ArticuloService articuloService;
    private final com.gestion.gestioncomidas.repositories.LineaElaboracionRepository lineaRepository;

    // Registra una entrada de mercancía. Si el lote ya existe, suma la cantidad.
    public Lote registrarEntrada(Long articuloId, EntradaLoteRequest request) {
        if (request.codigoLote() == null || request.codigoLote().isBlank()) {
            throw new IllegalArgumentException("El código de lote es obligatorio");
        }
        if (request.fechaCaducidad() == null) {
            throw new IllegalArgumentException("La fecha de caducidad es obligatoria");
        }
        if (request.cantidad() == null || request.cantidad().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que 0");
        }

        Articulo articulo = articuloService.buscarPorId(articuloId);

        Optional<Lote> existente =
                loteRepository.findByArticuloIdAndCodigoLote(articuloId, request.codigoLote());

        if (existente.isPresent()) {
            Lote lote = existente.get();
            if (!lote.getFechaCaducidad().equals(request.fechaCaducidad())) {
                throw new IllegalArgumentException(
                        "El lote " + request.codigoLote() + " ya existe con otra fecha de caducidad");
            }
            lote.setCantidad(lote.getCantidad().add(request.cantidad()));
            return loteRepository.save(lote);
        }

        Lote lote = new Lote();
        lote.setArticulo(articulo);
        lote.setCodigoLote(request.codigoLote());
        lote.setFechaCaducidad(request.fechaCaducidad());
        lote.setCantidad(request.cantidad());
        return loteRepository.save(lote);
    }

    public List<Lote> listarPorArticulo(Long articuloId) {
        // Comprueba que el artículo existe (si no, lanza el error)
        articuloService.buscarPorId(articuloId);
        return loteRepository.findByArticuloIdOrderByFechaCaducidadAsc(articuloId);
    }

    public BigDecimal stockTotal(Long articuloId) {
        BigDecimal total = BigDecimal.ZERO;
        for (Lote lote : listarPorArticulo(articuloId)) {
            total = total.add(lote.getCantidad());
        }
        return total;
    }

    // Salida de mercancía: se descuenta primero del lote que caduca antes
    @Transactional
    public List<String> registrarSalida(Long articuloId, BigDecimal cantidad) {
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que 0");
        }
        BigDecimal disponible = stockTotal(articuloId);
        if (disponible.compareTo(cantidad) < 0) {
            throw new IllegalArgumentException(
                    "Stock insuficiente: hay " + disponible + " y se piden " + cantidad);
        }

        List<String> detalle = new ArrayList<>();
        BigDecimal pendiente = cantidad;
        for (Lote lote : listarPorArticulo(articuloId)) {
            if (pendiente.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }
            if (lote.getCantidad().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal toma = lote.getCantidad().min(pendiente);
            lote.setCantidad(lote.getCantidad().subtract(toma));
            loteRepository.save(lote);
            pendiente = pendiente.subtract(toma);
            detalle.add("Lote " + lote.getCodigoLote() + ": " + toma);
        }
        return detalle;
    }

    public Lote buscarPorId(Long loteId) {
        return loteRepository.findById(loteId)
                .orElseThrow(() -> new IllegalArgumentException("No existe el lote con id " + loteId));
    }

    @Transactional
    public Lote actualizar(Long loteId, String codigoLote, java.time.LocalDate fechaCaducidad, BigDecimal cantidad) {
        if (codigoLote == null || codigoLote.isBlank()) {
            throw new IllegalArgumentException("El código de lote es obligatorio");
        }
        if (fechaCaducidad == null) {
            throw new IllegalArgumentException("La fecha de caducidad es obligatoria");
        }
        if (cantidad == null || cantidad.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa");
        }
        Lote lote = buscarPorId(loteId);
        Optional<Lote> otro = loteRepository.findByArticuloIdAndCodigoLote(lote.getArticulo().getId(), codigoLote.trim());
        if (otro.isPresent() && !otro.get().getId().equals(loteId)) {
            throw new IllegalArgumentException("Ya existe el lote " + codigoLote.trim() + " en este artículo");
        }
        for (var linea : lineaRepository.findByLoteId(loteId)) {
            if (fechaCaducidad.isBefore(linea.getElaboracion().getFecha())) {
                throw new IllegalArgumentException("Esa caducidad es anterior a una elaboración que usa este lote");
            }
        }
        lote.setCodigoLote(codigoLote.trim());
        lote.setFechaCaducidad(fechaCaducidad);
        lote.setCantidad(cantidad);
        return loteRepository.save(lote);
    }

    @Transactional
    public Long eliminar(Long loteId) {
        Lote lote = buscarPorId(loteId);
        if (lineaRepository.existsByLoteId(loteId)) {
            throw new IllegalArgumentException("No se puede borrar el lote " + lote.getCodigoLote()
                    + ": se usa en elaboraciones. Cámbialo antes en Trazabilidad");
        }
        Long articuloId = lote.getArticulo().getId();
        loteRepository.delete(lote);
        return articuloId;
    }
}
