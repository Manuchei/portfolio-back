package com.evagainzarain.portfolio.service;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.evagainzarain.portfolio.dto.FotografiaResponse;
import com.evagainzarain.portfolio.model.Fotografia;
import com.evagainzarain.portfolio.model.Reportaje;
import com.evagainzarain.portfolio.repository.FotografiaRepository;
import com.evagainzarain.portfolio.repository.ReportajeRepository;

@Service
@Transactional(readOnly = true)
public class PortfolioPublicoService {

	private final ReportajeRepository reportajeRepository;
	private final FotografiaRepository fotografiaRepository;
	private final AlmacenamientoService almacenamientoService;

	public PortfolioPublicoService(ReportajeRepository reportajeRepository, FotografiaRepository fotografiaRepository,
			AlmacenamientoService almacenamientoService) {

		this.reportajeRepository = reportajeRepository;
		this.fotografiaRepository = fotografiaRepository;
		this.almacenamientoService = almacenamientoService;
	}

	public List<FotografiaResponse> listarFotografias(Long reportajeId) {

		comprobarPublicado(reportajeId);

		return fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId).stream()
				.map(this::convertirAResponse).toList();
	}

	public Resource cargarArchivo(Long reportajeId, Long fotografiaId) {

		comprobarPublicado(reportajeId);

		Fotografia fotografia = fotografiaRepository.findById(fotografiaId).orElseThrow(this::noEncontrado);

		if (!fotografia.getReportaje().getId().equals(reportajeId)) {
			throw noEncontrado();
		}

		// El visor sigue mostrando el original.
		return almacenamientoService.cargar(fotografia.getNombreArchivo());
	}

	public Resource cargarPortada(Long reportajeId) {
		comprobarPublicado(reportajeId);

		Fotografia portada = fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId).stream()
				.filter(Fotografia::isPortada).findFirst().orElseThrow(this::noEncontrado);

		// La tarjeta del portfolio recibe una versión reducida.
		return almacenamientoService.cargarMiniatura(portada.getNombreArchivo());
	}

	private void comprobarPublicado(Long reportajeId) {
		Reportaje reportaje = reportajeRepository.findById(reportajeId).orElseThrow(this::noEncontrado);

		if (!reportaje.isPublicado()) {
			throw noEncontrado();
		}
	}

	private ResponseStatusException noEncontrado() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "El contenido no está disponible.");
	}

	private FotografiaResponse convertirAResponse(Fotografia fotografia) {

		return new FotografiaResponse(fotografia.getId(), fotografia.getNombreOriginal(),
				fotografia.getTextoAlternativo(), fotografia.getOrden(), fotografia.isPortada(),
				fotografia.getReportaje().getId());
	}
}