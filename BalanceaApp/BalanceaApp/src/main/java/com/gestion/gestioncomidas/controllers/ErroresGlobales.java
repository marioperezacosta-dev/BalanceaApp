package com.gestion.gestioncomidas.controllers;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

// Cualquier fallo se muestra con un mensaje claro y un botón para volver, nunca con un error técnico
@ControllerAdvice
public class ErroresGlobales {

    private static final Logger log = LoggerFactory.getLogger(ErroresGlobales.class);

    @ExceptionHandler(Exception.class)
    public String manejar(Exception e, Model model, HttpServletResponse respuesta) {
        String mensaje;
        if (e instanceof NoResourceFoundException) {
            respuesta.setStatus(404);
            mensaje = "Esa página no existe.";
        } else if (e instanceof IllegalArgumentException && e.getMessage() != null
                && !e.getMessage().startsWith("For input string")) {
            mensaje = e.getMessage();
        } else if (e instanceof DataIntegrityViolationException) {
            mensaje = "No se puede hacer porque ese dato ya se está usando en otro sitio, o ya existe.";
        } else {
            log.warn("Error controlado: ", e);
            mensaje = "Alguno de los datos no es correcto. Revisa lo que has escrito e inténtalo de nuevo.";
        }
        model.addAttribute("mensaje", mensaje);
        return "problema";
    }
}
