package com.gestion.gestioncomidas.controllers;

import com.gestion.gestioncomidas.services.ArticuloService;
import com.gestion.gestioncomidas.services.PlatoService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class PlatoWebController {

    private final PlatoService platoService;
    private final ArticuloService articuloService;

    @GetMapping("/platos")
    public String listar(Model model) {
        cargar(model);
        return "platos";
    }

    @PostMapping("/platos")
    public String crear(@RequestParam String nombre, Model model, RedirectAttributes redirect) {
        try {
            platoService.crear(nombre);
            redirect.addFlashAttribute("mensaje", "Plato creado. Ahora añádele sus ingredientes.");
            return "redirect:/platos";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargar(model);
            return "platos";
        }
    }

    @PostMapping("/platos/{id}/ingredientes")
    public String anadirIngrediente(@PathVariable Long id,
                                    @RequestParam(required = false) Long articuloId,
                                    Model model) {
        try {
            if (articuloId == null) {
                throw new IllegalArgumentException("Elige un ingrediente");
            }
            platoService.anadirIngrediente(id, articuloId);
            return "redirect:/platos";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargar(model);
            return "platos";
        }
    }

    @PostMapping("/platos/{id}/ingredientes/{articuloId}/quitar")
    public String quitarIngrediente(@PathVariable Long id, @PathVariable Long articuloId, Model model) {
        try {
            platoService.quitarIngrediente(id, articuloId);
            return "redirect:/platos";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargar(model);
            return "platos";
        }
    }

    private void cargar(Model model) {
        model.addAttribute("platos", platoService.listar());
        model.addAttribute("articulos", articuloService.listar());
        java.util.Map<Long, java.math.BigDecimal> costes = new java.util.HashMap<>();
        for (var p : platoService.listar()) {
            costes.put(p.getId(), platoService.costeTotal(p));
        }
        model.addAttribute("costes", costes);
    }

    @PostMapping("/platos/{id}/renombrar")
    public String renombrar(@PathVariable Long id, @RequestParam String nombre, RedirectAttributes redirect) {
        try {
            platoService.renombrar(id, nombre);
            redirect.addFlashAttribute("mensaje", "Plato actualizado");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/platos";
    }

    @PostMapping("/platos/{id}/borrar")
    public String borrar(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            platoService.eliminar(id);
            redirect.addFlashAttribute("mensaje", "Plato borrado");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/platos";
    }

    @PostMapping("/platos/{id}/ingredientes/{articuloId}/cantidad")
    public String cantidad(@PathVariable Long id, @PathVariable Long articuloId,
                           @RequestParam String cantidad, RedirectAttributes redirect) {
        try {
            platoService.cambiarCantidad(id, articuloId, new java.math.BigDecimal(cantidad.trim().replace(',', '.')));
            redirect.addFlashAttribute("mensaje", "Unidades actualizadas");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage().contains("For input") ? "Unidades no válidas" : e.getMessage());
        }
        return "redirect:/platos";
    }
}
