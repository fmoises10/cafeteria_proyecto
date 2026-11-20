package com.example.demo.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.model.Receta;

public interface RecetaRepository extends JpaRepository<Receta, Long> {

    List<Receta> findByProductoId(Long productoId);

    Optional<Receta> findByProductoIdAndInsumoId(
            Long productoId,
            Long insumoId);
}