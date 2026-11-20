package com.example.demo.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.demo.model.Receta;
import com.example.demo.repository.RecetaRepository;
import com.example.demo.repository.ProductoRepository;
import com.example.demo.repository.InsumoRepository;

@RestController
@RequestMapping("/recetas")
@CrossOrigin
public class RecetaController {

    private final RecetaRepository recetaRepository;
    private final ProductoRepository productoRepository;
    private final InsumoRepository insumoRepository;

    public RecetaController(
            RecetaRepository recetaRepository,
            ProductoRepository productoRepository,
            InsumoRepository insumoRepository) {

        this.recetaRepository = recetaRepository;
        this.productoRepository = productoRepository;
        this.insumoRepository = insumoRepository;
    }

    @GetMapping("/producto/{productoId}")
    public List<Receta> listarPorProducto(
            @PathVariable Long productoId) {

        return recetaRepository.findByProductoId(productoId);
    }

    @PostMapping
    public ResponseEntity<?> guardar(@RequestBody Receta receta) {

        if (receta.getProductoId() == null ||
                receta.getInsumoId() == null ||
                receta.getCantidad() == null ||
                receta.getCantidad() <= 0) {

            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Datos de receta inválidos"));
        }

        if (!productoRepository.existsById(receta.getProductoId())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "El producto no existe"));
        }

        if (!insumoRepository.existsById(receta.getInsumoId())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "El insumo no existe"));
        }

        Receta existente = recetaRepository
                .findByProductoIdAndInsumoId(
                        receta.getProductoId(),
                        receta.getInsumoId())
                .orElse(null);

        if (existente != null) {
            existente.setCantidad(receta.getCantidad());
            return ResponseEntity.ok(
                    recetaRepository.save(existente));
        }

        return ResponseEntity.ok(
                recetaRepository.save(receta));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {

        if (!recetaRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        recetaRepository.deleteById(id);

        return ResponseEntity.ok(
                Map.of("mensaje", "Receta eliminada correctamente"));
    }
}