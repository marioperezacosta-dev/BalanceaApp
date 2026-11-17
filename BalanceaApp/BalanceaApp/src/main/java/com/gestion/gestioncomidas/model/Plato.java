package com.gestion.gestioncomidas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Un plato de la carta y los ingredientes (artículos) que lleva
@Entity
@Table(name = "platos")
@Getter
@Setter
@NoArgsConstructor
public class Plato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    @ManyToMany
    @JoinTable(
            name = "plato_ingredientes",
            joinColumns = @JoinColumn(name = "plato_id"),
            inverseJoinColumns = @JoinColumn(name = "articulo_id")
    )
    private List<Articulo> ingredientes = new ArrayList<>();

    // Unidades de cada ingrediente en la receta (clave = id del artículo). Si falta, se entiende 1.
    @jakarta.persistence.ElementCollection
    @jakarta.persistence.CollectionTable(name = "plato_cantidades", joinColumns = @JoinColumn(name = "plato_id"))
    @jakarta.persistence.MapKeyColumn(name = "articulo_id")
    @Column(name = "cantidad")
    private java.util.Map<Long, java.math.BigDecimal> cantidades = new java.util.HashMap<>();
}
