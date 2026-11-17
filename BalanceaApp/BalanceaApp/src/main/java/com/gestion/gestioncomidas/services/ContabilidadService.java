package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.model.Apunte;
import com.gestion.gestioncomidas.model.Asiento;
import com.gestion.gestioncomidas.model.Cuenta;
import com.gestion.gestioncomidas.repositories.ApunteRepository;
import com.gestion.gestioncomidas.repositories.AsientoRepository;
import com.gestion.gestioncomidas.repositories.CuentaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContabilidadService {

    private final CuentaRepository cuentaRepository;
    private final AsientoRepository asientoRepository;
    private final ApunteRepository apunteRepository;

    // Una fila del balance de sumas y saldos
    @Getter
    @AllArgsConstructor
    public static class FilaBalance {
        private String codigo;
        private String nombre;
        private BigDecimal debe;
        private BigDecimal haber;
        private BigDecimal saldoDeudor;
        private BigDecimal saldoAcreedor;
    }

    // Una fila del libro mayor de una cuenta, con el saldo acumulado
    @Getter
    @AllArgsConstructor
    public static class MovimientoMayor {
        private LocalDate fecha;
        private Long asientoId;
        private String concepto;
        private BigDecimal debe;
        private BigDecimal haber;
        private BigDecimal saldo;
    }

    // ---------- Cuentas ----------

    public Cuenta crearCuenta(String codigo, String nombre) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código de la cuenta es obligatorio");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la cuenta es obligatorio");
        }
        if (cuentaRepository.existsByCodigo(codigo.trim())) {
            throw new IllegalArgumentException("Ya existe la cuenta " + codigo.trim());
        }
        Cuenta cuenta = new Cuenta();
        cuenta.setCodigo(codigo.trim());
        cuenta.setNombre(nombre.trim());
        return cuentaRepository.save(cuenta);
    }

    public List<Cuenta> listarCuentas() {
        return cuentaRepository.findAllByOrderByCodigoAsc();
    }

    public Cuenta actualizarCuenta(Long id, String codigo, String nombre) {
        if (codigo == null || codigo.isBlank() || nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("Código y nombre son obligatorios");
        }
        Cuenta cuenta = buscarCuenta(id);
        if (cuentaRepository.existsByCodigoAndIdNot(codigo.trim(), id)) {
            throw new IllegalArgumentException("Ya existe la cuenta " + codigo.trim());
        }
        cuenta.setCodigo(codigo.trim());
        cuenta.setNombre(nombre.trim());
        return cuentaRepository.save(cuenta);
    }

    public void eliminarCuenta(Long id) {
        Cuenta cuenta = buscarCuenta(id);
        if (apunteRepository.existsByCuentaId(id)) {
            throw new IllegalArgumentException("No se puede borrar la cuenta " + cuenta.getCodigo()
                    + ": tiene apuntes en el libro diario");
        }
        cuentaRepository.delete(cuenta);
    }

    private Cuenta buscarCuenta(Long id) {
        return cuentaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la cuenta con id " + id));
    }

    // ---------- Asientos ----------

    @Transactional
    public Asiento crearAsiento(LocalDate fecha, String concepto, List<String> cuentas,
                                List<String> debes, List<String> haberes) {
        Asiento asiento = new Asiento();
        rellenar(asiento, fecha, concepto, cuentas, debes, haberes);
        return asientoRepository.save(asiento);
    }

    @Transactional
    public Asiento actualizarAsiento(Long id, LocalDate fecha, String concepto, List<String> cuentas,
                                     List<String> debes, List<String> haberes) {
        Asiento asiento = buscarAsiento(id);
        rellenar(asiento, fecha, concepto, cuentas, debes, haberes);
        return asientoRepository.save(asiento);
    }

    @Transactional
    public void eliminarAsiento(Long id) {
        asientoRepository.delete(buscarAsiento(id));
    }

    public Asiento buscarAsiento(Long id) {
        return asientoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe el asiento " + id));
    }

    // Valida y deja el asiento con sus líneas. El asiento debe cuadrar (debe = haber).
    private void rellenar(Asiento asiento, LocalDate fecha, String concepto, List<String> cuentas,
                          List<String> debes, List<String> haberes) {
        if (fecha == null) {
            throw new IllegalArgumentException("La fecha es obligatoria");
        }
        if (concepto == null || concepto.isBlank()) {
            throw new IllegalArgumentException("El concepto es obligatorio");
        }

        List<Apunte> nuevos = new ArrayList<>();
        BigDecimal totalDebe = BigDecimal.ZERO;
        BigDecimal totalHaber = BigDecimal.ZERO;

        for (int i = 0; i < cuentas.size(); i++) {
            String codigo = cuentas.get(i).trim();
            if (codigo.isEmpty()) {
                continue;
            }
            BigDecimal debe = leerImporte(i < debes.size() ? debes.get(i) : "");
            BigDecimal haber = leerImporte(i < haberes.size() ? haberes.get(i) : "");

            if (debe.signum() < 0 || haber.signum() < 0) {
                throw new IllegalArgumentException("Los importes no pueden ser negativos (cuenta " + codigo + ")");
            }
            if (debe.signum() > 0 && haber.signum() > 0) {
                throw new IllegalArgumentException("La cuenta " + codigo + " no puede tener debe y haber a la vez");
            }
            if (debe.signum() == 0 && haber.signum() == 0) {
                throw new IllegalArgumentException("La cuenta " + codigo + " no tiene importe");
            }
            Cuenta cuenta = cuentaRepository.findByCodigo(codigo).orElse(null);
            if (cuenta == null) {
                throw new IllegalArgumentException("No existe la cuenta " + codigo + " (créala en Plan de cuentas)");
            }

            Apunte apunte = new Apunte();
            apunte.setAsiento(asiento);
            apunte.setCuenta(cuenta);
            apunte.setDebe(debe);
            apunte.setHaber(haber);
            nuevos.add(apunte);

            totalDebe = totalDebe.add(debe);
            totalHaber = totalHaber.add(haber);
        }

        if (nuevos.size() < 2) {
            throw new IllegalArgumentException("El asiento necesita al menos dos líneas");
        }
        if (totalDebe.compareTo(totalHaber) != 0) {
            throw new IllegalArgumentException(
                    "El asiento no cuadra: debe " + totalDebe + " y haber " + totalHaber
                    + " (diferencia " + totalDebe.subtract(totalHaber).abs() + ")");
        }
        asiento.setFecha(fecha);
        asiento.setConcepto(concepto.trim());
        asiento.getApuntes().clear();
        asiento.getApuntes().addAll(nuevos);
    }

    // ---------- Consultas ----------

    // Libro diario con filtros opcionales (los que lleguen vacíos no se aplican)
    public List<Asiento> diario(LocalDate desde, LocalDate hasta, String cuenta, String texto) {
        String busqueda = (texto == null || texto.isBlank()) ? null : texto.trim().toLowerCase();
        String codigo = (cuenta == null || cuenta.isBlank()) ? null : cuenta.trim();
        List<Asiento> resultado = new ArrayList<>();
        for (Asiento a : asientoRepository.findAllByOrderByFechaAscIdAsc()) {
            if (desde != null && a.getFecha().isBefore(desde)) {
                continue;
            }
            if (hasta != null && a.getFecha().isAfter(hasta)) {
                continue;
            }
            if (busqueda != null && !a.getConcepto().toLowerCase().contains(busqueda)) {
                continue;
            }
            if (codigo != null) {
                boolean usa = false;
                for (Apunte p : a.getApuntes()) {
                    if (p.getCuenta().getCodigo().equals(codigo)) {
                        usa = true;
                    }
                }
                if (!usa) {
                    continue;
                }
            }
            resultado.add(a);
        }
        return resultado;
    }

    public List<FilaBalance> balance(LocalDate desde, LocalDate hasta) {
        Map<String, BigDecimal[]> sumas = new TreeMap<>();
        Map<String, String> nombres = new TreeMap<>();

        for (Apunte apunte : apunteRepository.findAll()) {
            LocalDate fecha = apunte.getAsiento().getFecha();
            if ((desde != null && fecha.isBefore(desde)) || (hasta != null && fecha.isAfter(hasta))) {
                continue;
            }
            String codigo = apunte.getCuenta().getCodigo();
            nombres.put(codigo, apunte.getCuenta().getNombre());
            BigDecimal[] par = sumas.get(codigo);
            if (par == null) {
                par = new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
                sumas.put(codigo, par);
            }
            par[0] = par[0].add(apunte.getDebe());
            par[1] = par[1].add(apunte.getHaber());
        }

        List<FilaBalance> filas = new ArrayList<>();
        for (String codigo : sumas.keySet()) {
            BigDecimal debe = sumas.get(codigo)[0];
            BigDecimal haber = sumas.get(codigo)[1];
            BigDecimal saldo = debe.subtract(haber);
            BigDecimal deudor = BigDecimal.ZERO;
            BigDecimal acreedor = BigDecimal.ZERO;
            if (saldo.signum() > 0) {
                deudor = saldo;
            } else {
                acreedor = saldo.negate();
            }
            filas.add(new FilaBalance(codigo, nombres.get(codigo), debe, haber, deudor, acreedor));
        }
        return filas;
    }

    // Libro mayor: todos los movimientos de una cuenta, con saldo acumulado (deudor positivo)
    public List<MovimientoMayor> mayor(String codigo, LocalDate desde, LocalDate hasta) {
        List<MovimientoMayor> movimientos = new ArrayList<>();
        BigDecimal saldo = BigDecimal.ZERO;
        for (Asiento a : asientoRepository.findAllByOrderByFechaAscIdAsc()) {
            if ((desde != null && a.getFecha().isBefore(desde)) || (hasta != null && a.getFecha().isAfter(hasta))) {
                continue;
            }
            for (Apunte p : a.getApuntes()) {
                if (p.getCuenta().getCodigo().equals(codigo)) {
                    saldo = saldo.add(p.getDebe()).subtract(p.getHaber());
                    movimientos.add(new MovimientoMayor(a.getFecha(), a.getId(), a.getConcepto(),
                            p.getDebe(), p.getHaber(), saldo));
                }
            }
        }
        return movimientos;
    }

    // Acepta 1234.56, 1234,56 y 1.234,56
    private BigDecimal leerImporte(String texto) {
        if (texto == null || texto.isBlank()) {
            return BigDecimal.ZERO;
        }
        String limpio = texto.trim().replace(" ", "");
        if (limpio.contains(",")) {
            limpio = limpio.replace(".", "").replace(',', '.');
        }
        try {
            return new BigDecimal(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Importe no válido: " + texto);
        }
    }

    @Getter
    @AllArgsConstructor
    public static class FilaInforme {
        private String codigo;
        private String nombre;
        private BigDecimal importe;
    }

    // Informe a dos columnas (gastos/ingresos o activo/pasivo)
    @Getter
    @AllArgsConstructor
    public static class Informe {
        private String tituloIzq;
        private String tituloDer;
        private List<FilaInforme> izq;
        private List<FilaInforme> der;
        private BigDecimal totalIzq;
        private BigDecimal totalDer;
        private String resultado;
    }

    private static BigDecimal suma(List<FilaInforme> filas) {
        BigDecimal t = BigDecimal.ZERO;
        for (FilaInforme f : filas) {
            t = t.add(f.getImporte());
        }
        return t;
    }

    // Cuenta de pérdidas y ganancias: grupo 6 (gastos) frente a grupo 7 (ingresos)
    public Informe resultados(LocalDate desde, LocalDate hasta) {
        List<FilaInforme> gastos = new ArrayList<>();
        List<FilaInforme> ingresos = new ArrayList<>();
        for (FilaBalance f : balance(desde, hasta)) {
            if (f.getCodigo().startsWith("6")) {
                gastos.add(new FilaInforme(f.getCodigo(), f.getNombre(), f.getSaldoDeudor().subtract(f.getSaldoAcreedor())));
            } else if (f.getCodigo().startsWith("7")) {
                ingresos.add(new FilaInforme(f.getCodigo(), f.getNombre(), f.getSaldoAcreedor().subtract(f.getSaldoDeudor())));
            }
        }
        BigDecimal tg = suma(gastos);
        BigDecimal ti = suma(ingresos);
        BigDecimal r = ti.subtract(tg);
        String texto = r.signum() >= 0 ? "BENEFICIO: " + r : "PÉRDIDA: " + r.negate();
        return new Informe("Gastos (grupo 6)", "Ingresos (grupo 7)", gastos, ingresos, tg, ti, texto);
    }

    // Balance de situación: saldos deudores = activo, acreedores = pasivo y patrimonio neto
    public Informe situacion(LocalDate desde, LocalDate hasta) {
        List<FilaInforme> activo = new ArrayList<>();
        List<FilaInforme> pasivo = new ArrayList<>();
        BigDecimal resultado = BigDecimal.ZERO;
        for (FilaBalance f : balance(desde, hasta)) {
            char grupo = f.getCodigo().charAt(0);
            if (grupo >= '1' && grupo <= '5') {
                if (f.getSaldoDeudor().signum() > 0) {
                    activo.add(new FilaInforme(f.getCodigo(), f.getNombre(), f.getSaldoDeudor()));
                } else if (f.getSaldoAcreedor().signum() > 0) {
                    pasivo.add(new FilaInforme(f.getCodigo(), f.getNombre(), f.getSaldoAcreedor()));
                }
            } else if (grupo == '6' || grupo == '7') {
                resultado = resultado.add(f.getSaldoAcreedor()).subtract(f.getSaldoDeudor());
            }
        }
        if (resultado.signum() > 0) {
            pasivo.add(new FilaInforme("129", "Resultado del ejercicio (beneficio)", resultado));
        } else if (resultado.signum() < 0) {
            activo.add(new FilaInforme("129", "Resultado del ejercicio (pérdida)", resultado.negate()));
        }
        BigDecimal ta = suma(activo);
        BigDecimal tp = suma(pasivo);
        String texto = ta.compareTo(tp) == 0 ? "Cuadra: activo = pasivo + neto" : "No cuadra: revisa los asientos";
        return new Informe("Activo", "Pasivo y patrimonio neto", activo, pasivo, ta, tp, texto);
    }

    // Asientos rápidos. tipo: compra, venta, pago (a proveedor) o cobro (de cliente).
    // medio: "aplazado" (a crédito), "572" banco o "570" caja.
    @Transactional
    public Asiento asientoRapido(String tipo, LocalDate fecha, String concepto, BigDecimal importe,
                                 BigDecimal ivaPct, String cuentaGI, String medio) {
        if (importe == null || importe.signum() <= 0) {
            throw new IllegalArgumentException("El importe debe ser mayor que cero");
        }
        boolean aplazado = "aplazado".equals(medio);
        List<String> cu = new ArrayList<>();
        List<String> de = new ArrayList<>();
        List<String> ha = new ArrayList<>();
        BigDecimal iva = ivaPct == null ? BigDecimal.ZERO : ivaPct;
        BigDecimal cuota = importe.multiply(iva).divide(new BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
        BigDecimal total = importe.add(cuota);
        String cuentaLibre = (cuentaGI == null || cuentaGI.isBlank()) ? null : cuentaGI.trim();
        switch (tipo) {
            case "compra" -> {
                String pago = aplazado ? "400" : medio;
                linea(cu, de, ha, cuentaLibre != null ? cuentaLibre : "600", importe, null);
                if (cuota.signum() > 0) {
                    linea(cu, de, ha, "472", cuota, null);
                }
                linea(cu, de, ha, pago, null, total);
            }
            case "venta" -> {
                String cobro = aplazado ? "430" : medio;
                linea(cu, de, ha, cobro, total, null);
                linea(cu, de, ha, cuentaLibre != null ? cuentaLibre : "700", null, importe);
                if (cuota.signum() > 0) {
                    linea(cu, de, ha, "477", null, cuota);
                }
            }
            case "pago" -> {
                if (aplazado) {
                    throw new IllegalArgumentException("Elige banco o caja para el pago");
                }
                linea(cu, de, ha, "400", importe, null);
                linea(cu, de, ha, medio, null, importe);
            }
            case "cobro" -> {
                if (aplazado) {
                    throw new IllegalArgumentException("Elige banco o caja para el cobro");
                }
                linea(cu, de, ha, medio, importe, null);
                linea(cu, de, ha, "430", null, importe);
            }
            default -> throw new IllegalArgumentException("Tipo de operación no válido");
        }
        return crearAsiento(fecha, concepto, cu, de, ha);
    }

    private void linea(List<String> cu, List<String> de, List<String> ha, String cuenta, BigDecimal debe, BigDecimal haber) {
        cu.add(cuenta);
        de.add(debe == null ? "" : debe.toPlainString());
        ha.add(haber == null ? "" : haber.toPlainString());
    }
}
