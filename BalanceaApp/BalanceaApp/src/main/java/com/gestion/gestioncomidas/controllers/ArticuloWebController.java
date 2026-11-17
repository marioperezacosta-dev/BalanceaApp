package com.gestion.gestioncomidas.controllers;

import com.gestion.gestioncomidas.dto.EntradaLoteRequest;
import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.services.ArticuloService;
import com.gestion.gestioncomidas.services.LoteService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class ArticuloWebController {

    private final ArticuloService articuloService;
    private final LoteService loteService;

    @GetMapping("/")
    public String inicio() {
        return "inicio";
    }

    @GetMapping("/articulos")
    public String listar(Model model) {
        cargarLista(model);
        return "articulos";
    }

    @PostMapping("/articulos")
    public String crear(@ModelAttribute Articulo articulo, Model model) {
        try {
            Articulo creado = articuloService.crear(articulo);
            return "redirect:/articulos/" + creado.getId();
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargarLista(model);
            return "articulos";
        }
    }

    @GetMapping("/articulos/{id}")
    public String detalle(@PathVariable Long id, Model model) {
        return pantallaDetalle(id, model);
    }

    @PostMapping("/articulos/{id}/entrada")
    public String entrada(@PathVariable Long id,
                          @RequestParam(required = false) String codigoLote,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCaducidad,
                          @RequestParam(required = false) BigDecimal cantidad,
                          Model model, RedirectAttributes redirect) {
        try {
            loteService.registrarEntrada(id, new EntradaLoteRequest(codigoLote, fechaCaducidad, cantidad));
            redirect.addFlashAttribute("mensaje", "Entrada registrada correctamente");
            return "redirect:/articulos/" + id;
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaDetalle(id, model);
        }
    }

    @PostMapping("/articulos/{id}/salida")
    public String salida(@PathVariable Long id,
                         @RequestParam(required = false) BigDecimal cantidad,
                         Model model, RedirectAttributes redirect) {
        try {
            List<String> detalle = loteService.registrarSalida(id, cantidad);
            redirect.addFlashAttribute("detalleSalida", detalle);
            return "redirect:/articulos/" + id;
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaDetalle(id, model);
        }
    }

    private String pantallaDetalle(Long id, Model model) {
        try {
            model.addAttribute("articulo", articuloService.buscarPorId(id));
            model.addAttribute("lotes", loteService.listarPorArticulo(id));
            model.addAttribute("stock", loteService.stockTotal(id));
            model.addAttribute("hoy", LocalDate.now());
            return "articulo";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargarLista(model);
            return "articulos";
        }
    }

    private void cargarLista(Model model) {
        List<Articulo> articulos = articuloService.listar();
        Map<Long, BigDecimal> stocks = new HashMap<>();
        for (Articulo a : articulos) {
            stocks.put(a.getId(), loteService.stockTotal(a.getId()));
        }
        model.addAttribute("articulos", articulos);
        model.addAttribute("stocks", stocks);
    }

    @PostMapping("/articulos/{id}/editar")
    public String editar(@PathVariable Long id, @RequestParam String codigo, @RequestParam String nombre,
                         @RequestParam String unidad,
                         @RequestParam(required = false) BigDecimal precioCosto, Model model, RedirectAttributes redirect) {
        try {
            articuloService.actualizar(id, codigo, nombre, unidad);
            articuloService.actualizarPrecio(id, precioCosto);
            redirect.addFlashAttribute("mensaje", "Artículo actualizado");
            return "redirect:/articulos/" + id;
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaDetalle(id, model);
        }
    }

    @PostMapping("/articulos/{id}/borrar")
    public String borrar(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            articuloService.eliminar(id);
            redirect.addFlashAttribute("mensaje", "Artículo borrado");
            return "redirect:/articulos";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaDetalle(id, model);
        }
    }

    @PostMapping("/articulos/{id}/lotes/{loteId}/editar")
    public String editarLote(@PathVariable Long id, @PathVariable Long loteId,
                             @RequestParam(required = false) String codigoLote,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaCaducidad,
                             @RequestParam(required = false) BigDecimal cantidad,
                             Model model, RedirectAttributes redirect) {
        try {
            loteService.actualizar(loteId, codigoLote, fechaCaducidad, cantidad);
            redirect.addFlashAttribute("mensaje", "Lote actualizado");
            return "redirect:/articulos/" + id;
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaDetalle(id, model);
        }
    }

    @PostMapping("/articulos/{id}/lotes/{loteId}/borrar")
    public String borrarLote(@PathVariable Long id, @PathVariable Long loteId,
                             Model model, RedirectAttributes redirect) {
        try {
            loteService.eliminar(loteId);
            redirect.addFlashAttribute("mensaje", "Lote borrado");
            return "redirect:/articulos/" + id;
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaDetalle(id, model);
        }
    }
}
