package com.gestion.gestioncomidas.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

// Datos que se envían para registrar una entrada de mercancía de un lote
public record EntradaLoteRequest(
        String codigoLote,
        LocalDate fechaCaducidad,
        BigDecimal cantidad
) {
}
