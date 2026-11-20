
package com.example.demo.controller;

import com.example.demo.model.Insumo;
import com.example.demo.repository.InsumoRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/insumos")
public class InsumoController {

    private final InsumoRepository insumoRepository;

    public InsumoController(InsumoRepository insumoRepository) {
        this.insumoRepository = insumoRepository;
    }

    @PostMapping
    public Insumo guardar(@RequestBody Insumo insumo) {
        return insumoRepository.save(insumo);
    }

    @GetMapping
    public List<Insumo> listar() {
        return insumoRepository.findAll();
    }

    @GetMapping("/{id}")
    public Insumo buscar(@PathVariable Long id) {
        return insumoRepository.findById(id).orElse(null);
    }

    // ACTUALIZAR SOLAMENTE EL STOCK
    @PatchMapping("/{id}/stock")
    public Insumo actualizarStock(
            @PathVariable Long id,
            @RequestBody Map<String, Double> datos) {

        Insumo insumo = insumoRepository.findById(id).orElse(null);

        if (insumo == null) {
            return null;
        }

        Double stock = datos.get("stock");

        if (stock == null || stock < 0) {
            throw new IllegalArgumentException("El stock debe ser mayor o igual a cero.");
        }

        insumo.setStock(stock);

        return insumoRepository.save(insumo);
    }

    // ACTUALIZAR INSUMO COMPLETO
    @PutMapping("/{id}")
    public Insumo actualizar(
            @PathVariable Long id,
            @RequestBody Insumo datos) {

        Insumo insumo = insumoRepository.findById(id).orElse(null);

        if (insumo == null) {
            return null;
        }

        insumo.setNombre(datos.getNombre());
        insumo.setUnidad(datos.getUnidad());
        insumo.setStock(datos.getStock());

        return insumoRepository.save(insumo);
    }
}
