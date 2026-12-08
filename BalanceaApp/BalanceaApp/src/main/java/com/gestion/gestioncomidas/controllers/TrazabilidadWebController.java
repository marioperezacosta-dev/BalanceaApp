package com.gestion.gestioncomidas.controllers;

import org.springframework.web.bind.annotation.PathVariable;
import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.model.Elaboracion;
import com.gestion.gestioncomidas.model.Lote;
import com.gestion.gestioncomidas.services.ArticuloService;
import com.gestion.gestioncomidas.services.LoteService;
import com.gestion.gestioncomidas.services.PlatoService;
import com.gestion.gestioncomidas.services.TrazabilidadService;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/trazabilidad")
@RequiredArgsConstructor
public class TrazabilidadWebController {

    private final TrazabilidadService trazabilidadService;
    private final PlatoService platoService;
    private final ArticuloService articuloService;
    private final LoteService loteService;

    // ---------- Consulta, filtros y cambio de lote ----------

    @GetMapping
    public String consultar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                            @RequestParam(required = false) Long platoId,
                            @RequestParam(required = false) Long articuloId,
                            @RequestParam(required = false) String texto,
                            Model model) {
        cargar(model, desde, hasta, platoId, articuloId, texto);
        return "trazabilidad";
    }

    @PostMapping("/cambiar-lote")
    public String cambiarLote(@RequestParam(required = false) List<Long> lineaIds,
                              @RequestParam(required = false) Long loteId,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                              @RequestParam(required = false) Long platoId,
                              @RequestParam(required = false) Long articuloId,
                              @RequestParam(required = false) String texto,
                              Model model, RedirectAttributes redirect) {
        try {
            int cambiadas = trazabilidadService.cambiarLote(lineaIds, loteId);
            redirect.addFlashAttribute("mensaje", "Lote cambiado en " + cambiadas + " línea(s)");
            redirect.addAttribute("desde", iso(desde));
            redirect.addAttribute("hasta", iso(hasta));
            redirect.addAttribute("platoId", platoId);
            redirect.addAttribute("articuloId", articuloId);
            redirect.addAttribute("texto", texto);
            return "redirect:/trazabilidad";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargar(model, desde, hasta, platoId, articuloId, texto);
            return "trazabilidad";
        }
    }

    // ---------- Registrar un plato cocinado ----------

    @GetMapping("/nueva")
    public String nueva(@RequestParam(required = false) Long platoId, Model model) {
        return pantallaNueva(platoId, LocalDate.now(), model);
    }

    @PostMapping("/nueva")
    public String guardarNueva(@RequestParam Long platoId,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                               @RequestParam Map<String, String> parametros,
                               Model model, RedirectAttributes redirect) {
        try {
            // Los lotes llegan como lote-<idArticulo> = <idLote>
            Map<Long, Long> lotes = new HashMap<>();
            for (Map.Entry<String, String> entrada : parametros.entrySet()) {
                if (entrada.getKey().startsWith("lote-") && !entrada.getValue().isBlank()) {
                    lotes.put(Long.valueOf(entrada.getKey().substring(5)), Long.valueOf(entrada.getValue()));
                }
            }
            Elaboracion elaboracion = trazabilidadService.crearElaboracion(platoId, fecha, lotes);
            redirect.addFlashAttribute("mensaje", "Elaboración registrada");
            redirect.addAttribute("desde", iso(fecha));
            redirect.addAttribute("hasta", iso(fecha));
            redirect.addAttribute("platoId", elaboracion.getPlato().getId());
            return "redirect:/trazabilidad";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaNueva(platoId, fecha, model);
        }
    }

    // ---------- Métodos auxiliares ----------

    // Fecha en formato aaaa-mm-dd para la URL (si no, Spring usa el formato corto del idioma)
    private String iso(LocalDate fecha) {
        return fecha == null ? null : fecha.toString();
    }

    private String pantallaNueva(Long platoId, LocalDate fecha, Model model) {
        model.addAttribute("platos", platoService.listar());
        model.addAttribute("fecha", fecha);
        if (platoId != null) {
            try {
                model.addAttribute("plato", platoService.buscarPorId(platoId));
                model.addAttribute("lotesPorArticulo", lotesPorArticulo(articuloService.listar()));
            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            }
        }
        return "nueva-elaboracion";
    }

    private void cargar(Model model, LocalDate desde, LocalDate hasta, Long platoId,
                        Long articuloId, String texto) {
        List<Articulo> articulos = articuloService.listar();
        model.addAttribute("lineas", trazabilidadService.buscar(desde, hasta, platoId, articuloId, texto));
        model.addAttribute("platos", platoService.listar());
        model.addAttribute("articulos", articulos);
        model.addAttribute("lotesPorArticulo", lotesPorArticulo(articulos));
        model.addAttribute("cambios", trazabilidadService.ultimosCambios());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("platoId", platoId);
        model.addAttribute("articuloId", articuloId);
        model.addAttribute("texto", texto);
        Articulo elegido = null;
        for (Articulo a : articulos) {
            if (a.getId().equals(articuloId)) {
                elegido = a;
            }
        }
        model.addAttribute("articuloElegido", elegido);
        model.addAttribute("lotesNuevos", elegido == null ? List.of() : loteService.listarPorArticulo(elegido.getId()));
        model.addAttribute("hoy", LocalDate.now());
    }

    private Map<Long, List<Lote>> lotesPorArticulo(List<Articulo> articulos) {
        Map<Long, List<Lote>> mapa = new HashMap<>();
        for (Articulo articulo : articulos) {
            mapa.put(articulo.getId(), loteService.listarPorArticulo(articulo.getId()));
        }
        return mapa;
    }

    // ---------- Editar y borrar una elaboración ----------

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable Long id, Model model) {
        return pantallaEditar(id, model);
    }

    @PostMapping("/{id}/editar")
    public String guardarEdicion(@PathVariable Long id,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                 @RequestParam Map<String, String> parametros,
                                 Model model, RedirectAttributes redirect) {
        try {
            Map<Long, Long> lotes = new HashMap<>();
            for (Map.Entry<String, String> entrada : parametros.entrySet()) {
                if (entrada.getKey().startsWith("lote-") && !entrada.getValue().isBlank()) {
                    lotes.put(Long.valueOf(entrada.getKey().substring(5)), Long.valueOf(entrada.getValue()));
                }
            }
            trazabilidadService.actualizarElaboracion(id, fecha, lotes);
            redirect.addFlashAttribute("mensaje", "Elaboración actualizada");
            return "redirect:/trazabilidad";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaEditar(id, model);
        }
    }

    @PostMapping("/{id}/borrar")
    public String borrar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            trazabilidadService.eliminarElaboracion(id);
            redirect.addFlashAttribute("mensaje", "Elaboración borrada");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/trazabilidad";
    }

    private String pantallaEditar(Long id, Model model) {
        try {
            Elaboracion elaboracion = trazabilidadService.buscarElaboracion(id);
            model.addAttribute("elaboracion", elaboracion);
            model.addAttribute("lotesPorArticulo", lotesPorArticulo(articuloService.listar()));
            return "editar-elaboracion";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargar(model, null, null, null, null, null);
            return "trazabilidad";
        }
    }
}
