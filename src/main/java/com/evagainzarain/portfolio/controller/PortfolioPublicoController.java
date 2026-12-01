package com.evagainzarain.portfolio.controller;

import java.util.List;
import java.util.Locale;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.evagainzarain.portfolio.dto.FotografiaResponse;
import com.evagainzarain.portfolio.service.PortfolioPublicoService;

@RestController
@RequestMapping("/api/reportajes")
public class PortfolioPublicoController {

	private final PortfolioPublicoService portfolioPublicoService;

	public PortfolioPublicoController(PortfolioPublicoService portfolioPublicoService) {

		this.portfolioPublicoService = portfolioPublicoService;
	}

	@GetMapping("/{reportajeId}/fotografias")
	public List<FotografiaResponse> listarFotografias(@PathVariable("reportajeId") Long reportajeId) {

		return portfolioPublicoService.listarFotografias(reportajeId);
	}

	@GetMapping("/{reportajeId}/portada")
	public ResponseEntity<Resource> obtenerPortada(@PathVariable("reportajeId") Long reportajeId) {

		return respuestaImagen(portfolioPublicoService.cargarPortada(reportajeId));
	}

	@GetMapping("/{reportajeId}/fotografias/{fotografiaId}/archivo")
	public ResponseEntity<Resource> obtenerArchivo(@PathVariable("reportajeId") Long reportajeId,
			@PathVariable("fotografiaId") Long fotografiaId) {

		return respuestaImagen(portfolioPublicoService.cargarArchivo(reportajeId, fotografiaId));
	}

	private ResponseEntity<Resource> respuestaImagen(Resource recurso) {

		String nombre = recurso.getFilename();
		MediaType tipo = MediaType.APPLICATION_OCTET_STREAM;

		if (nombre != null) {
			nombre = nombre.toLowerCase(Locale.ROOT);

			if (nombre.endsWith(".jpg") || nombre.endsWith(".jpeg")) {
				tipo = MediaType.IMAGE_JPEG;
			} else if (nombre.endsWith(".png")) {
				tipo = MediaType.IMAGE_PNG;
			} else if (nombre.endsWith(".webp")) {
				tipo = MediaType.parseMediaType("image/webp");
			}
		}

		return ResponseEntity.ok().contentType(tipo).cacheControl(CacheControl.noStore()).body(recurso);
	}
}