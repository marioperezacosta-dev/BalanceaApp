package com.gestion.gestioncomidas;

import com.gestion.gestioncomidas.dto.EntradaLoteRequest;
import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.model.Lote;
import com.gestion.gestioncomidas.model.Plato;
import com.gestion.gestioncomidas.repositories.ArticuloRepository;
import com.gestion.gestioncomidas.services.ArticuloService;
import com.gestion.gestioncomidas.services.ContabilidadService;
import com.gestion.gestioncomidas.services.LoteService;
import com.gestion.gestioncomidas.services.PlatoService;
import com.gestion.gestioncomidas.services.TrazabilidadService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Datos de ejemplo para la demo (solo con el perfil demo)
@Component
@Profile("demo")
@Order(2)
@RequiredArgsConstructor
public class DatosDemo implements CommandLineRunner {

    private final ArticuloRepository articuloRepository;
    private final ArticuloService articuloService;
    private final LoteService loteService;
    private final PlatoService platoService;
    private final TrazabilidadService trazabilidadService;
    private final ContabilidadService contabilidadService;

    @Override
    public void run(String... args) {
        if (articuloRepository.count() > 0) {
            return;
        }

        LocalDate hoy = LocalDate.now();

        // Artículos
        Articulo arroz    = articulo("ARR-001", "Arroz bomba", "kg", "2.40");
        Articulo pollo    = articulo("POL-001", "Pollo de corral", "kg", "6.90");
        Articulo tomate   = articulo("TOM-001", "Tomate triturado", "kg", "1.80");
        Articulo aceite   = articulo("ACE-001", "Aceite de oliva virgen extra", "l", "8.50");
        Articulo huevos   = articulo("HUE-001", "Huevos camperos", "ud", "0.25");
        Articulo patata   = articulo("PAT-001", "Patata", "kg", "0.90");
        Articulo cebolla  = articulo("CEB-001", "Cebolla", "kg", "1.10");
        Articulo pimiento = articulo("PIM-001", "Pimiento rojo", "kg", "2.60");

        // Lotes
        Lote arroz1    = lote(arroz,    "L-ARR-2401", hoy.plusMonths(8),  "25");
        lote(arroz, "L-ARR-2402", hoy.plusMonths(11), "25");
        Lote pollo1    = lote(pollo,    "L-POL-1207", hoy.plusDays(2),    "8");
        lote(pollo, "L-POL-1210", hoy.plusDays(6),    "12");
        Lote tomate1   = lote(tomate,   "L-TOM-0912", hoy.plusMonths(5),  "15");
        Lote aceite1   = lote(aceite,   "L-ACE-0311", hoy.plusMonths(14), "20");
        Lote huevos1   = lote(huevos,   "L-HUE-1203", hoy.plusDays(4),    "120");
        lote(huevos, "L-HUE-1208", hoy.plusDays(18),  "180");
        Lote patata1   = lote(patata,   "L-PAT-1130", hoy.plusDays(12),   "40");
        Lote cebolla1  = lote(cebolla,  "L-CEB-1201", hoy.plusDays(20),   "15");
        Lote pimiento1 = lote(pimiento, "L-PIM-1205", hoy.plusDays(7),    "6");

        // Platos
        Plato paella = plato("Paella de pollo", Map.of(
                arroz, "0.10", pollo, "0.15", tomate, "0.03", aceite, "0.02", pimiento, "0.03"));
        Plato tortilla = plato("Tortilla de patatas", Map.of(
                patata, "0.20", huevos, "2", cebolla, "0.05", aceite, "0.03"));
        Plato pisto = plato("Pisto con huevo", Map.of(
                tomate, "0.10", pimiento, "0.08", cebolla, "0.06", aceite, "0.02", huevos, "1"));

        // Elaboraciones
        elaboracion(paella, hoy.minusDays(3), List.of(arroz1, pollo1, tomate1, aceite1, pimiento1));
        elaboracion(tortilla, hoy.minusDays(2), List.of(patata1, huevos1, cebolla1, aceite1));
        elaboracion(pisto, hoy.minusDays(1), List.of(tomate1, pimiento1, cebolla1, aceite1, huevos1));
        elaboracion(paella, hoy, List.of(arroz1, pollo1, tomate1, aceite1, pimiento1));

        // Asientos
        contabilidadService.crearAsiento(hoy.minusDays(20), "Aportación de capital inicial",
                List.of("572", "100"), List.of("10000", ""), List.of("", "10000"));

        contabilidadService.asientoRapido("compra", hoy.minusDays(15), "Compra de género a proveedor",
                new BigDecimal("850"), new BigDecimal("10"), null, "aplazado");
        contabilidadService.asientoRapido("compra", hoy.minusDays(14), "Alquiler del local",
                new BigDecimal("900"), new BigDecimal("21"), "621", "572");
        contabilidadService.asientoRapido("compra", hoy.minusDays(10), "Factura de electricidad",
                new BigDecimal("180"), new BigDecimal("21"), "628", "572");
        contabilidadService.asientoRapido("venta", hoy.minusDays(7), "Ventas de la semana (tarjeta)",
                new BigDecimal("1250"), new BigDecimal("10"), null, "572");
        contabilidadService.asientoRapido("venta", hoy.minusDays(6), "Ventas de la semana (efectivo)",
                new BigDecimal("640"), new BigDecimal("10"), null, "570");
        contabilidadService.asientoRapido("pago", hoy.minusDays(5), "Pago a proveedor de género",
                new BigDecimal("935"), null, null, "572");
        contabilidadService.asientoRapido("venta", hoy.minusDays(2), "Catering para empresa",
                new BigDecimal("480"), new BigDecimal("10"), null, "aplazado");
    }

    private Articulo articulo(String codigo, String nombre, String unidad, String precio) {
        Articulo articulo = new Articulo();
        articulo.setCodigo(codigo);
        articulo.setNombre(nombre);
        articulo.setUnidad(unidad);
        articulo.setPrecioCosto(new BigDecimal(precio));
        return articuloService.crear(articulo);
    }

    private Lote lote(Articulo articulo, String codigo, LocalDate caducidad, String cantidad) {
        EntradaLoteRequest entrada = new EntradaLoteRequest(codigo, caducidad, new BigDecimal(cantidad));
        return loteService.registrarEntrada(articulo.getId(), entrada);
    }

    private Plato plato(String nombre, Map<Articulo, String> receta) {
        Plato plato = platoService.crear(nombre);
        receta.forEach((articulo, cantidad) -> {
            platoService.anadirIngrediente(plato.getId(), articulo.getId());
            platoService.cambiarCantidad(plato.getId(), articulo.getId(), new BigDecimal(cantidad));
        });
        return plato;
    }

    private void elaboracion(Plato plato, LocalDate fecha, List<Lote> lotes) {
        Map<Long, Long> lotePorArticulo = new HashMap<>();
        for (Lote lote : lotes) {
            lotePorArticulo.put(lote.getArticulo().getId(), lote.getId());
        }
        trazabilidadService.crearElaboracion(plato.getId(), fecha, lotePorArticulo);
    }
}
