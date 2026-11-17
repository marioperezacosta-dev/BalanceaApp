package com.gestion.gestioncomidas.controllers;

import com.gestion.gestioncomidas.model.Asiento;
import com.gestion.gestioncomidas.services.ContabilidadService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/contabilidad")
@RequiredArgsConstructor
public class ContabilidadWebController {

    private final ContabilidadService contabilidadService;

    @GetMapping
    public String inicio() {
        return "contabilidad-inicio";
    }

    // ---------- Plan de cuentas ----------

    @GetMapping("/cuentas")
    public String cuentas(Model model) {
        model.addAttribute("cuentas", contabilidadService.listarCuentas());
        return "cuentas";
    }

    @PostMapping("/cuentas")
    public String crearCuenta(@RequestParam String codigo, @RequestParam String nombre,
                              Model model, RedirectAttributes redirect) {
        try {
            contabilidadService.crearCuenta(codigo, nombre);
            redirect.addFlashAttribute("mensaje", "Cuenta creada");
            return "redirect:/contabilidad/cuentas";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return cuentas(model);
        }
    }

    @PostMapping("/cuentas/{id}/editar")
    public String editarCuenta(@PathVariable Long id, @RequestParam String codigo, @RequestParam String nombre,
                               RedirectAttributes redirect) {
        try {
            contabilidadService.actualizarCuenta(id, codigo, nombre);
            redirect.addFlashAttribute("mensaje", "Cuenta actualizada");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/contabilidad/cuentas";
    }

    @PostMapping("/cuentas/{id}/borrar")
    public String borrarCuenta(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            contabilidadService.eliminarCuenta(id);
            redirect.addFlashAttribute("mensaje", "Cuenta borrada");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/contabilidad/cuentas";
    }

    // ---------- Libro diario ----------

    @GetMapping("/diario")
    public String diario(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(required = false) String cuenta,
                         @RequestParam(required = false) String texto,
                         Model model) {
        cargarDiario(model, desde, hasta, cuenta, texto);
        model.addAttribute("fecha", LocalDate.now());
        return "diario";
    }

    @PostMapping("/diario")
    public String crearAsiento(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                               @RequestParam String concepto,
                               @RequestParam(value = "cuenta", required = false) List<String> cuentas,
                               @RequestParam(value = "debe", required = false) List<String> debes,
                               @RequestParam(value = "haber", required = false) List<String> haberes,
                               Model model, RedirectAttributes redirect) {
        try {
            Asiento asiento = contabilidadService.crearAsiento(fecha, concepto,
                    orVacio(cuentas), orVacio(debes), orVacio(haberes));
            redirect.addFlashAttribute("mensaje", "Asiento " + asiento.getId() + " registrado");
            return "redirect:/contabilidad/diario";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargarDiario(model, null, null, null, null);
            model.addAttribute("fecha", fecha);
            model.addAttribute("concepto", concepto);
            return "diario";
        }
    }

    @GetMapping("/diario/{id}/editar")
    public String editarAsiento(@PathVariable Long id, Model model) {
        return pantallaEditar(id, model);
    }

    @PostMapping("/diario/{id}/editar")
    public String guardarAsiento(@PathVariable Long id,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                 @RequestParam String concepto,
                                 @RequestParam(value = "cuenta", required = false) List<String> cuentas,
                                 @RequestParam(value = "debe", required = false) List<String> debes,
                                 @RequestParam(value = "haber", required = false) List<String> haberes,
                                 Model model, RedirectAttributes redirect) {
        try {
            contabilidadService.actualizarAsiento(id, fecha, concepto, orVacio(cuentas), orVacio(debes), orVacio(haberes));
            redirect.addFlashAttribute("mensaje", "Asiento " + id + " actualizado");
            return "redirect:/contabilidad/diario";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return pantallaEditar(id, model);
        }
    }

    @PostMapping("/diario/{id}/borrar")
    public String borrarAsiento(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            contabilidadService.eliminarAsiento(id);
            redirect.addFlashAttribute("mensaje", "Asiento " + id + " borrado");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/contabilidad/diario";
    }

    // ---------- Balance y mayor ----------

    @GetMapping("/balance")
    public String balance(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                          Model model) {
        var filas = contabilidadService.balance(desde, hasta);
        BigDecimal debe = BigDecimal.ZERO;
        BigDecimal haber = BigDecimal.ZERO;
        for (var f : filas) {
            debe = debe.add(f.getDebe());
            haber = haber.add(f.getHaber());
        }
        model.addAttribute("filas", filas);
        model.addAttribute("totalDebe", debe);
        model.addAttribute("totalHaber", haber);
        model.addAttribute("cuadra", debe.compareTo(haber) == 0);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "balance";
    }

    @GetMapping("/mayor")
    public String mayor(@RequestParam(required = false) String cuenta,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                        Model model) {
        model.addAttribute("cuentas", contabilidadService.listarCuentas());
        model.addAttribute("cuenta", cuenta);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        if (cuenta != null && !cuenta.isBlank()) {
            var movimientos = contabilidadService.mayor(cuenta, desde, hasta);
            BigDecimal debe = BigDecimal.ZERO;
            BigDecimal haber = BigDecimal.ZERO;
            for (var m : movimientos) {
                debe = debe.add(m.getDebe());
                haber = haber.add(m.getHaber());
            }
            model.addAttribute("movimientos", movimientos);
            model.addAttribute("totalDebe", debe);
            model.addAttribute("totalHaber", haber);
            model.addAttribute("saldo", debe.subtract(haber));
        }
        return "mayor";
    }

    // ---------- Auxiliares ----------

    private String pantallaEditar(Long id, Model model) {
        try {
            model.addAttribute("asiento", contabilidadService.buscarAsiento(id));
            model.addAttribute("cuentas", contabilidadService.listarCuentas());
            return "editar-asiento";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            cargarDiario(model, null, null, null, null);
            model.addAttribute("fecha", LocalDate.now());
            return "diario";
        }
    }

    private void cargarDiario(Model model, LocalDate desde, LocalDate hasta, String cuenta, String texto) {
        model.addAttribute("asientos", contabilidadService.diario(desde, hasta, cuenta, texto));
        model.addAttribute("cuentas", contabilidadService.listarCuentas());
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        model.addAttribute("cuentaFiltro", cuenta);
        model.addAttribute("texto", texto);
    }

    private List<String> orVacio(List<String> lista) {
        return lista == null ? List.of() : lista;
    }

    // ---------- Informes y asientos rápidos ----------

    @GetMapping("/resultados")
    public String resultados(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                             Model model) {
        return informe("Cuenta de pérdidas y ganancias", "/contabilidad/resultados",
                contabilidadService.resultados(desde, hasta), desde, hasta, model);
    }

    @GetMapping("/situacion")
    public String situacion(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                            Model model) {
        return informe("Balance de situación", "/contabilidad/situacion",
                contabilidadService.situacion(desde, hasta), desde, hasta, model);
    }

    private String informe(String titulo, String ruta, Object informe, LocalDate desde, LocalDate hasta, Model model) {
        model.addAttribute("titulo", titulo);
        model.addAttribute("ruta", ruta);
        model.addAttribute("informe", informe);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "informe";
    }

    @GetMapping("/iva")
    public String iva(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                      Model model) {
        var sop = contabilidadService.mayor("472", desde, hasta);
        var rep = contabilidadService.mayor("477", desde, hasta);
        BigDecimal totSop = BigDecimal.ZERO;
        BigDecimal totRep = BigDecimal.ZERO;
        for (var m : sop) {
            totSop = totSop.add(m.getDebe()).subtract(m.getHaber());
        }
        for (var m : rep) {
            totRep = totRep.add(m.getHaber()).subtract(m.getDebe());
        }
        model.addAttribute("sop", sop);
        model.addAttribute("rep", rep);
        model.addAttribute("totSop", totSop);
        model.addAttribute("totRep", totRep);
        model.addAttribute("resultado", totRep.subtract(totSop));
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "iva";
    }

    @GetMapping("/factura")
    public String factura(Model model) {
        model.addAttribute("fecha", LocalDate.now());
        model.addAttribute("cuentas", contabilidadService.listarCuentas());
        return "factura";
    }

    @PostMapping("/factura")
    public String guardarFactura(@RequestParam String tipo,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                 @RequestParam String concepto, @RequestParam String importe,
                                 @RequestParam(required = false) String iva,
                                 @RequestParam(required = false) String cuenta,
                                 @RequestParam String medio, Model model, RedirectAttributes redirect) {
        try {
            String t = importe.trim();
            if (t.contains(",")) {
                t = t.replace(".", "").replace(',', '.');
            }
            BigDecimal imp = new BigDecimal(t);
            BigDecimal pct = (iva == null || iva.isBlank()) ? BigDecimal.ZERO : new BigDecimal(iva.trim());
            Asiento a = contabilidadService.asientoRapido(tipo, fecha, concepto, imp, pct, cuenta, medio);
            redirect.addFlashAttribute("mensaje", "Asiento " + a.getId() + " creado");
            return "redirect:/contabilidad/diario";
        } catch (NumberFormatException e) {
            model.addAttribute("error", "Importe no válido");
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }
        model.addAttribute("fecha", fecha);
        model.addAttribute("cuentas", contabilidadService.listarCuentas());
        return "factura";
    }
}
