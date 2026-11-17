package com.gestion.gestioncomidas.controllers;

import com.gestion.gestioncomidas.dto.EntradaLoteRequest;
import com.gestion.gestioncomidas.model.Lote;
import com.gestion.gestioncomidas.services.LoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/articulos/{articuloId}/lotes")
@RequiredArgsConstructor
public class LoteController {

    private final LoteService loteService;

    @PostMapping
    public ResponseEntity<?> registrarEntrada(@PathVariable Long articuloId,
                                              @RequestBody EntradaLoteRequest request) {
        try {
            Lote lote = loteService.registrarEntrada(articuloId, request);
            return ResponseEntity.status(201).body(lote);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping
    public ResponseEntity<?> listar(@PathVariable Long articuloId) {
        try {
            return ResponseEntity.ok(loteService.listarPorArticulo(articuloId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
