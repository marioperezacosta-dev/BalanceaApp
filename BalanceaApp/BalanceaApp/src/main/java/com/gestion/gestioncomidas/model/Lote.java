package com.gestion.gestioncomidas.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "lotes",
        uniqueConstraints = @UniqueConstraint(columnNames = {"articulo_id", "codigo_lote"})
)
@Getter
@Setter
@NoArgsConstructor
public class Lote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Un lote pertenece a un artículo. No se muestra en el JSON para evitar ciclos.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articulo_id")
    @JsonIgnore
    private Articulo articulo;

    @Column(name = "codigo_lote", nullable = false)
    private String codigoLote;

    @Column(name = "fecha_caducidad", nullable = false)
    private LocalDate fechaCaducidad;

    // Cantidad que queda disponible en este lote
    @Column(nullable = false)
    private BigDecimal cantidad;
}
