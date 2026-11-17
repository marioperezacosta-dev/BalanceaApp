package com.gestion.gestioncomidas.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Una línea de un asiento: una cuenta con un importe en el debe o en el haber
@Entity
@Table(name = "apuntes")
@Getter
@Setter
@NoArgsConstructor
public class Apunte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "asiento_id")
    private Asiento asiento;

    @ManyToOne(optional = false)
    @JoinColumn(name = "cuenta_id")
    private Cuenta cuenta;

    @Column(nullable = false)
    private BigDecimal debe = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal haber = BigDecimal.ZERO;
}
