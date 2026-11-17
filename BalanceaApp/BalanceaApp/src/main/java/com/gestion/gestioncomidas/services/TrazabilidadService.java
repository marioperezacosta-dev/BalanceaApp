package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.model.CambioLote;
import com.gestion.gestioncomidas.model.Elaboracion;
import com.gestion.gestioncomidas.model.LineaElaboracion;
import com.gestion.gestioncomidas.model.Lote;
import com.gestion.gestioncomidas.model.Plato;
import com.gestion.gestioncomidas.repositories.CambioLoteRepository;
import com.gestion.gestioncomidas.repositories.ElaboracionRepository;
import com.gestion.gestioncomidas.repositories.LineaElaboracionRepository;
import com.gestion.gestioncomidas.repositories.LoteRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TrazabilidadService {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PlatoService platoService;
    private final ElaboracionRepository elaboracionRepository;
    private final LineaElaboracionRepository lineaRepository;
    private final LoteRepository loteRepository;
    private final CambioLoteRepository cambioLoteRepository;

    // Registra un plato cocinado: un lote por cada ingrediente (clave = id del artículo, valor = id del lote)
    @Transactional
    public Elaboracion crearElaboracion(Long platoId, LocalDate fecha, Map<Long, Long> lotePorArticulo) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        Plato plato = platoService.buscarPorId(platoId);
        if (plato.getIngredientes().isEmpty()) {
            throw new IllegalArgumentException("El plato no tiene ingredientes. Añádelos en la pantalla Platos");
        }

        Elaboracion elaboracion = new Elaboracion();
        elaboracion.setFecha(fecha);
        elaboracion.setPlato(plato);

        for (Articulo articulo : plato.getIngredientes()) {
            Long loteId = lotePorArticulo.get(articulo.getId());
            if (loteId == null) {
                throw new IllegalArgumentException("Falta elegir el lote de " + articulo.getNombre());
            }
            Lote lote = buscarLote(loteId);
            comprobarLote(lote, articulo, fecha);

            LineaElaboracion linea = new LineaElaboracion();
            linea.setElaboracion(elaboracion);
            linea.setArticulo(articulo);
            linea.setLote(lote);
            elaboracion.getLineas().add(linea);
        }
        return elaboracionRepository.save(elaboracion);
    }

    // Busca líneas de elaboraciones. Los filtros que lleguen vacíos (null) no se aplican.
    public List<LineaElaboracion> buscar(LocalDate desde, LocalDate hasta, Long platoId,
                                         Long articuloId, String texto) {
        Sort orden = Sort.by(
                Sort.Order.desc("elaboracion.fecha"),
                Sort.Order.desc("elaboracion.id"),
                Sort.Order.asc("id"));

        String busqueda = null;
        if (texto != null && !texto.isBlank()) {
            busqueda = texto.trim().toLowerCase();
        }

        List<LineaElaboracion> resultado = new ArrayList<>();
        for (LineaElaboracion linea : lineaRepository.findAll(orden)) {
            LocalDate fecha = linea.getElaboracion().getFecha();
            Plato plato = linea.getElaboracion().getPlato();

            if (desde != null && fecha.isBefore(desde)) {
                continue;
            }
            if (hasta != null && fecha.isAfter(hasta)) {
                continue;
            }
            if (platoId != null && !plato.getId().equals(platoId)) {
                continue;
            }
            if (articuloId != null && !linea.getArticulo().getId().equals(articuloId)) {
                continue;
            }
            if (busqueda != null) {
                boolean coincide = plato.getNombre().toLowerCase().contains(busqueda)
                        || linea.getArticulo().getNombre().toLowerCase().contains(busqueda)
                        || linea.getLote().getCodigoLote().toLowerCase().contains(busqueda);
                if (!coincide) {
                    continue;
                }
            }
            resultado.add(linea);
        }
        return resultado;
    }

    // Cambia el lote solo en las líneas marcadas. Si algo falla, no se cambia ninguna.
    @Transactional
    public int cambiarLote(List<Long> lineaIds, Long loteId) {
        if (lineaIds == null || lineaIds.isEmpty()) {
            throw new IllegalArgumentException("Marca al menos una línea");
        }
        if (loteId == null) {
            throw new IllegalArgumentException("Elige el lote nuevo");
        }
        Lote nuevo = buscarLote(loteId);

        int cambiadas = 0;
        for (Long lineaId : lineaIds) {
            Optional<LineaElaboracion> encontrada = lineaRepository.findById(lineaId);
            if (encontrada.isEmpty()) {
                throw new IllegalArgumentException("No existe la línea " + lineaId);
            }
            LineaElaboracion linea = encontrada.get();
            Lote anterior = linea.getLote();
            if (anterior.getId().equals(nuevo.getId())) {
                continue;
            }
            LocalDate fecha = linea.getElaboracion().getFecha();
            comprobarLote(nuevo, linea.getArticulo(), fecha);

            linea.setLote(nuevo);
            lineaRepository.save(linea);

            CambioLote cambio = new CambioLote();
            cambio.setFechaHora(LocalDateTime.now());
            cambio.setDescripcion(linea.getElaboracion().getPlato().getNombre()
                    + " (" + fecha.format(FORMATO) + ") · " + linea.getArticulo().getNombre()
                    + ": lote " + anterior.getCodigoLote() + " → lote " + nuevo.getCodigoLote());
            cambioLoteRepository.save(cambio);
            cambiadas++;
        }
        if (cambiadas == 0) {
            throw new IllegalArgumentException("Las líneas marcadas ya tienen ese lote");
        }
        return cambiadas;
    }

    public List<CambioLote> ultimosCambios() {
        return cambioLoteRepository.findTop50ByOrderByFechaHoraDesc();
    }

    private Lote buscarLote(Long loteId) {
        Optional<Lote> lote = loteRepository.findById(loteId);
        if (lote.isEmpty()) {
            throw new IllegalArgumentException("No existe el lote con id " + loteId);
        }
        return lote.get();
    }

    // El lote tiene que ser del ingrediente y no estar caducado el día de la elaboración
    private void comprobarLote(Lote lote, Articulo articulo, LocalDate fechaElaboracion) {
        if (!lote.getArticulo().getId().equals(articulo.getId())) {
            throw new IllegalArgumentException(
                    "El lote " + lote.getCodigoLote() + " no corresponde a " + articulo.getNombre());
        }
        if (lote.getFechaCaducidad().isBefore(fechaElaboracion)) {
            throw new IllegalArgumentException(
                    "El lote " + lote.getCodigoLote() + " de " + articulo.getNombre() + " caducaba el "
                    + lote.getFechaCaducidad().format(FORMATO) + ", antes de la elaboración del "
                    + fechaElaboracion.format(FORMATO));
        }
    }

    public Elaboracion buscarElaboracion(Long id) {
        return elaboracionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la elaboración " + id));
    }

    // Edita fecha y lotes de una elaboración (clave = id del artículo, valor = id del lote). Queda registrado.
    @Transactional
    public void actualizarElaboracion(Long id, LocalDate fecha, Map<Long, Long> lotePorArticulo) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        Elaboracion elaboracion = buscarElaboracion(id);
        List<String> cambios = new ArrayList<>();
        if (!fecha.equals(elaboracion.getFecha())) {
            cambios.add("fecha " + elaboracion.getFecha().format(FORMATO) + " → " + fecha.format(FORMATO));
        }
        for (LineaElaboracion linea : elaboracion.getLineas()) {
            Long loteId = lotePorArticulo.get(linea.getArticulo().getId());
            Lote lote = loteId == null ? linea.getLote() : buscarLote(loteId);
            comprobarLote(lote, linea.getArticulo(), fecha);
            if (!lote.getId().equals(linea.getLote().getId())) {
                cambios.add(linea.getArticulo().getNombre() + ": lote " + linea.getLote().getCodigoLote()
                        + " → lote " + lote.getCodigoLote());
            }
            linea.setLote(lote);
        }
        if (cambios.isEmpty()) {
            throw new IllegalArgumentException("No has cambiado nada");
        }
        elaboracion.setFecha(fecha);
        elaboracionRepository.save(elaboracion);
        registrar("Editada elaboración " + elaboracion.getPlato().getNombre() + ": " + String.join("; ", cambios));
    }

    @Transactional
    public void eliminarElaboracion(Long id) {
        Elaboracion elaboracion = buscarElaboracion(id);
        String texto = "Borrada elaboración " + elaboracion.getPlato().getNombre()
                + " del " + elaboracion.getFecha().format(FORMATO);
        elaboracionRepository.delete(elaboracion);
        registrar(texto);
    }

    private void registrar(String descripcion) {
        CambioLote cambio = new CambioLote();
        cambio.setFechaHora(LocalDateTime.now());
        cambio.setDescripcion(descripcion.length() > 500 ? descripcion.substring(0, 500) : descripcion);
        cambioLoteRepository.save(cambio);
    }
}
