package com.gestion.gestioncomidas.services;

import com.gestion.gestioncomidas.dto.EntradaLoteRequest;
import com.gestion.gestioncomidas.model.Articulo;
import com.gestion.gestioncomidas.model.Lote;
import com.gestion.gestioncomidas.repositories.LineaElaboracionRepository;
import com.gestion.gestioncomidas.repositories.LoteRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoteServiceTest {

    private static final Long ARTICULO_ID = 1L;
    private static final LocalDate HOY = LocalDate.now();

    @Mock
    private LoteRepository loteRepository;

    @Mock
    private ArticuloService articuloService;

    @Mock
    private LineaElaboracionRepository lineaRepository;

    @InjectMocks
    private LoteService loteService;

    // ---------- Salidas (FEFO) ----------

    @Test
    void salidaDescuentaPrimeroDelLoteQueCaducaAntes() {
        Lote caducaAntes = lote("L-1", HOY.plusDays(5), "3");
        Lote caducaDespues = lote("L-2", HOY.plusDays(20), "10");
        prepararLotes(caducaAntes, caducaDespues);

        List<String> detalle = loteService.registrarSalida(ARTICULO_ID, new BigDecimal("5"));

        assertThat(caducaAntes.getCantidad()).isEqualByComparingTo("0");
        assertThat(caducaDespues.getCantidad()).isEqualByComparingTo("8");
        assertThat(detalle).containsExactly("Lote L-1: 3", "Lote L-2: 2");
    }

    @Test
    void salidaSinStockSuficienteNoModificaNingunLote() {
        prepararLotes(lote("L-1", HOY.plusDays(5), "3"), lote("L-2", HOY.plusDays(20), "10"));

        assertThatThrownBy(() -> loteService.registrarSalida(ARTICULO_ID, new BigDecimal("20")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Stock insuficiente");
        verify(loteRepository, never()).save(any());
    }

    @Test
    void salidaConCantidadCeroEsRechazada() {
        assertThatThrownBy(() -> loteService.registrarSalida(ARTICULO_ID, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- Entradas ----------

    @Test
    void entradaEnLoteExistenteSumaLaCantidad() {
        Lote existente = lote("L-1", HOY.plusDays(10), "5");
        when(articuloService.buscarPorId(ARTICULO_ID)).thenReturn(new Articulo());
        when(loteRepository.findByArticuloIdAndCodigoLote(ARTICULO_ID, "L-1")).thenReturn(Optional.of(existente));
        when(loteRepository.save(any(Lote.class))).thenAnswer(llamada -> llamada.getArgument(0));

        Lote resultado = loteService.registrarEntrada(ARTICULO_ID,
                new EntradaLoteRequest("L-1", HOY.plusDays(10), new BigDecimal("3")));

        assertThat(resultado.getCantidad()).isEqualByComparingTo("8");
    }

    @Test
    void entradaEnLoteExistenteConOtraCaducidadEsRechazada() {
        Lote existente = lote("L-1", HOY.plusDays(10), "5");
        when(articuloService.buscarPorId(ARTICULO_ID)).thenReturn(new Articulo());
        when(loteRepository.findByArticuloIdAndCodigoLote(ARTICULO_ID, "L-1")).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> loteService.registrarEntrada(ARTICULO_ID,
                new EntradaLoteRequest("L-1", HOY.plusDays(30), new BigDecimal("3"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("otra fecha de caducidad");
        verify(loteRepository, never()).save(any());
    }

    @Test
    void entradaSinCodigoDeLoteEsRechazada() {
        assertThatThrownBy(() -> loteService.registrarEntrada(ARTICULO_ID,
                new EntradaLoteRequest(" ", HOY.plusDays(10), new BigDecimal("3"))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ---------- Auxiliares ----------

    private void prepararLotes(Lote... lotes) {
        when(articuloService.buscarPorId(ARTICULO_ID)).thenReturn(new Articulo());
        when(loteRepository.findByArticuloIdOrderByFechaCaducidadAsc(ARTICULO_ID)).thenReturn(List.of(lotes));
    }

    private Lote lote(String codigo, LocalDate caducidad, String cantidad) {
        Lote lote = new Lote();
        lote.setCodigoLote(codigo);
        lote.setFechaCaducidad(caducidad);
        lote.setCantidad(new BigDecimal(cantidad));
        return lote;
    }
}
