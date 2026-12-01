package com.evagainzarain.portfolio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.evagainzarain.portfolio.model.Categoria;
import com.evagainzarain.portfolio.model.Reportaje;

public interface ReportajeRepository extends JpaRepository<Reportaje, Long> {

	List<Reportaje> findByPublicadoTrueOrderByIdDesc();

	List<Reportaje> findByPublicadoTrueAndCategoriaOrderByIdDesc(Categoria categoria);

	List<Reportaje> findByPublicadoFalseOrderByIdDesc();
}