package com.gestion.gestioncomidas;

import com.gestion.gestioncomidas.model.Cuenta;
import com.gestion.gestioncomidas.repositories.CuentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Carga unas cuentas básicas del Plan General Contable la primera vez que arranca
@Component
@Order(1)
@RequiredArgsConstructor
public class DatosIniciales implements CommandLineRunner {

    private final CuentaRepository cuentaRepository;

    @Override
    public void run(String... args) {
        if (cuentaRepository.count() > 0) {
            return;
        }
        String[][] cuentas = {
                {"100", "Capital social"},
                {"129", "Resultado del ejercicio"},
                {"300", "Mercaderías"},
                {"400", "Proveedores"},
                {"410", "Acreedores por prestaciones de servicios"},
                {"430", "Clientes"},
                {"472", "Hacienda Pública, IVA soportado"},
                {"477", "Hacienda Pública, IVA repercutido"},
                {"570", "Caja, euros"},
                {"572", "Bancos c/c, euros"},
                {"600", "Compras de mercaderías"},
                {"621", "Arrendamientos y cánones"},
                {"628", "Suministros"},
                {"640", "Sueldos y salarios"},
                {"700", "Ventas de mercaderías"}
        };
        for (String[] datos : cuentas) {
            Cuenta cuenta = new Cuenta();
            cuenta.setCodigo(datos[0]);
            cuenta.setNombre(datos[1]);
            cuentaRepository.save(cuenta);
        }
    }
}
