package com.evagainzarain.portfolio.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.evagainzarain.portfolio.dto.ReportajeRequest;
import com.evagainzarain.portfolio.dto.ReportajeResponse;
import com.evagainzarain.portfolio.model.Categoria;
import com.evagainzarain.portfolio.service.ReportajeService;

import jakarta.validation.Valid;

@RestController
public class ReportajeController {

	private final ReportajeService reportajeService;

	public ReportajeController(ReportajeService reportajeService) {
		this.reportajeService = reportajeService;
	}

	@GetMapping("/api/reportajes")
	public List<ReportajeResponse> listarPublicados(@RequestParam(required = false) Categoria categoria) {

		return reportajeService.listarPublicados(categoria);
	}

	@PostMapping("/api/admin/reportajes")
	public ResponseEntity<ReportajeResponse> crear(@Valid @RequestBody ReportajeRequest request) {

		ReportajeResponse response = reportajeService.crear(request);

		return ResponseEntity.created(URI.create("/api/admin/reportajes/" + response.id())).body(response);
	}
}