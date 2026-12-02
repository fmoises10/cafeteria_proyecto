package com.example.demo.repository;

import com.example.demo.model.Contenedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContenedorRepository extends JpaRepository<Contenedor, Long> {

    List<Contenedor> findByInsumoIdOrderByIdAsc(Long insumoId);

}