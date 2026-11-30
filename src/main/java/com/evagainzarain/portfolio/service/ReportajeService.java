package com.evagainzarain.portfolio.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.evagainzarain.portfolio.dto.ReportajeRequest;
import com.evagainzarain.portfolio.dto.ReportajeResponse;
import com.evagainzarain.portfolio.model.Categoria;
import com.evagainzarain.portfolio.model.Reportaje;
import com.evagainzarain.portfolio.repository.ReportajeRepository;

@Service
@Transactional(readOnly = true)
public class ReportajeService {

	private final ReportajeRepository reportajeRepository;

	public ReportajeService(ReportajeRepository reportajeRepository) {
		this.reportajeRepository = reportajeRepository;
	}

	@Transactional
	public ReportajeResponse crear(ReportajeRequest request) {
		Reportaje reportaje = new Reportaje();

		reportaje.setTitulo(request.titulo().strip());
		reportaje.setDescripcion(request.descripcion() == null ? null : request.descripcion().strip());
		reportaje.setCategoria(request.categoria());
		reportaje.setPublicado(false);

		Reportaje guardado = reportajeRepository.save(reportaje);

		return convertirAResponse(guardado);
	}

	public List<ReportajeResponse> listarPublicados(Categoria categoria) {
		List<Reportaje> reportajes;

		if (categoria == null) {
			reportajes = reportajeRepository.findByPublicadoTrueOrderByIdDesc();
		} else {
			reportajes = reportajeRepository.findByPublicadoTrueAndCategoriaOrderByIdDesc(categoria);
		}

		return reportajes.stream().map(this::convertirAResponse).toList();
	}

	private ReportajeResponse convertirAResponse(Reportaje reportaje) {
		return new ReportajeResponse(reportaje.getId(), reportaje.getTitulo(), reportaje.getDescripcion(),
				reportaje.getCategoria(), reportaje.isPublicado());
	}
}