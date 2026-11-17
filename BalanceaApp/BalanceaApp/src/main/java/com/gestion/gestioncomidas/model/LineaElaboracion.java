package com.gestion.gestioncomidas.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Un ingrediente de una elaboración y el lote que se usó
@Entity
@Table(name = "lineas_elaboracion")
@Getter
@Setter
@NoArgsConstructor
public class LineaElaboracion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "elaboracion_id")
    private Elaboracion elaboracion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "articulo_id")
    private Articulo articulo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "lote_id")
    private Lote lote;
}
