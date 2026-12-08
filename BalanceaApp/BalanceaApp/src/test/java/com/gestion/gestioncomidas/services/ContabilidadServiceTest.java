package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.model.Apunte;
import com.gestion.gestioncomidas.model.Asiento;
import com.gestion.gestioncomidas.model.Cuenta;
import com.gestion.gestioncomidas.repositories.ApunteRepository;
import com.gestion.gestioncomidas.repositories.AsientoRepository;
import com.gestion.gestioncomidas.repositories.CuentaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContabilidadServiceTest {

    private static final LocalDate HOY = LocalDate.now();

    @Mock
    private CuentaRepository cuentaRepository;

    @Mock
    private AsientoRepository asientoRepository;

    @Mock
    private ApunteRepository apunteRepository;

    @InjectMocks
    private ContabilidadService contabilidadService;

    // ---------- Asientos manuales ----------

    @Test
    void asientoQueCuadraSeGuardaConSusApuntes() {
        prepararCuentas();
        prepararGuardado();

        Asiento asiento = contabilidadService.crearAsiento(HOY, "Aportación de capital",
                List.of("572", "100"), List.of("1000", ""), List.of("", "1000"));

        assertThat(asiento.getApuntes()).hasSize(2);
        assertThat(apunte(asiento, "572").getDebe()).isEqualByComparingTo("1000");
        assertThat(apunte(asiento, "100").getHaber()).isEqualByComparingTo("1000");
    }

    @Test
    void asientoQueNoCuadraEsRechazado() {
        prepararCuentas();

        assertThatThrownBy(() -> contabilidadService.crearAsiento(HOY, "Descuadrado",
                List.of("572", "100"), List.of("100", ""), List.of("", "90")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no cuadra");
        verify(asientoRepository, never()).save(any());
    }

    @Test
    void asientoConCuentaInexistenteEsRechazado() {
        when(cuentaRepository.findByCodigo("999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contabilidadService.crearAsiento(HOY, "Cuenta inventada",
                List.of("999", "100"), List.of("50", ""), List.of("", "50")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No existe la cuenta 999");
    }

    @Test
    void importesConComaDecimalSeInterpretanBien() {
        prepararCuentas();
        prepararGuardado();

        Asiento asiento = contabilidadService.crearAsiento(HOY, "Importe con decimales",
                List.of("572", "700"), List.of("1.250,50", ""), List.of("", "1250.50"));

        assertThat(apunte(asiento, "572").getDebe()).isEqualByComparingTo("1250.50");
    }

    // ---------- Asientos rápidos ----------

    @Test
    void ventaCalculaElIvaRepercutido() {
        prepararCuentas();
        prepararGuardado();

        Asiento asiento = contabilidadService.asientoRapido("venta", HOY, "Venta",
                new BigDecimal("100"), new BigDecimal("10"), null, "572");

        assertThat(apunte(asiento, "572").getDebe()).isEqualByComparingTo("110");
        assertThat(apunte(asiento, "700").getHaber()).isEqualByComparingTo("100");
        assertThat(apunte(asiento, "477").getHaber()).isEqualByComparingTo("10");
    }

    @Test
    void compraAplazadaVaAProveedoresConIvaSoportado() {
        prepararCuentas();
        prepararGuardado();

        Asiento asiento = contabilidadService.asientoRapido("compra", HOY, "Compra",
                new BigDecimal("200"), new BigDecimal("21"), null, "aplazado");

        assertThat(apunte(asiento, "600").getDebe()).isEqualByComparingTo("200");
        assertThat(apunte(asiento, "472").getDebe()).isEqualByComparingTo("42");
        assertThat(apunte(asiento, "400").getHaber()).isEqualByComparingTo("242");
    }

    @Test
    void asientoRapidoConImporteCeroEsRechazado() {
        assertThatThrownBy(() -> contabilidadService.asientoRapido("venta", HOY, "Vacío",
                BigDecimal.ZERO, new BigDecimal("10"), null, "572"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- Auxiliares ----------

    // Cualquier código de cuenta existe y se devuelve con ese código
    private void prepararCuentas() {
        when(cuentaRepository.findByCodigo(anyString())).thenAnswer(llamada -> {
            Cuenta cuenta = new Cuenta();
            cuenta.setCodigo(llamada.getArgument(0));
            return Optional.of(cuenta);
        });
    }

    private void prepararGuardado() {
        when(asientoRepository.save(any(Asiento.class))).thenAnswer(llamada -> llamada.getArgument(0));
    }

    private Apunte apunte(Asiento asiento, String codigoCuenta) {
        return asiento.getApuntes().stream()
                .filter(a -> a.getCuenta().getCodigo().equals(codigoCuenta))
                .findFirst()
                .orElseThrow();
    }
}
