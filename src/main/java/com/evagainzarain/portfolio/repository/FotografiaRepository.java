package com.evagainzarain.portfolio.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.evagainzarain.portfolio.model.Fotografia;

public interface FotografiaRepository extends JpaRepository<Fotografia, Long> {

	List<Fotografia> findByReportaje_IdOrderByOrdenAscIdAsc(Long reportajeId);

	long countByReportaje_Id(Long reportajeId);
}