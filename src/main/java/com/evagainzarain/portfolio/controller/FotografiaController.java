package com.evagainzarain.portfolio.controller;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.evagainzarain.portfolio.dto.FotografiaResponse;
import com.evagainzarain.portfolio.dto.FotografiaTextoAlternativoRequest;
import com.evagainzarain.portfolio.service.FotografiaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/reportajes")
public class FotografiaController {

	private final FotografiaService fotografiaService;

	public FotografiaController(FotografiaService fotografiaService) {
		this.fotografiaService = fotografiaService;
	}

	@PostMapping(value = "/{reportajeId}/fotografias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public FotografiaResponse subir(@PathVariable("reportajeId") Long reportajeId,
			@RequestParam("archivo") MultipartFile archivo) {

		return fotografiaService.subir(reportajeId, archivo);
	}

	@GetMapping("/{reportajeId}/fotografias")
	public List<FotografiaResponse> listar(@PathVariable("reportajeId") Long reportajeId) {

		return fotografiaService.listarPorReportaje(reportajeId);
	}

	@PutMapping("/{reportajeId}/fotografias/{fotografiaId}/texto-alternativo")
	public FotografiaResponse actualizarTextoAlternativo(@PathVariable("reportajeId") Long reportajeId,
			@PathVariable("fotografiaId") Long fotografiaId,
			@Valid @RequestBody FotografiaTextoAlternativoRequest request) {

		return fotografiaService.actualizarTextoAlternativo(reportajeId, fotografiaId, request);
	}

	@PutMapping("/{reportajeId}/fotografias/{fotografiaId}/portada")
	public List<FotografiaResponse> cambiarPortada(@PathVariable("reportajeId") Long reportajeId,
			@PathVariable("fotografiaId") Long fotografiaId) {

		return fotografiaService.cambiarPortada(reportajeId, fotografiaId);
	}

	@PutMapping("/{reportajeId}/fotografias/{fotografiaId}/orden")
	public List<FotografiaResponse> mover(@PathVariable("reportajeId") Long reportajeId,
			@PathVariable("fotografiaId") Long fotografiaId, @RequestParam("direccion") String direccion) {

		return fotografiaService.mover(reportajeId, fotografiaId, direccion);
	}

	@DeleteMapping("/{reportajeId}/fotografias/{fotografiaId}")
	public List<FotografiaResponse> eliminar(@PathVariable("reportajeId") Long reportajeId,
			@PathVariable("fotografiaId") Long fotografiaId) {

		return fotografiaService.eliminar(reportajeId, fotografiaId);
	}

	@GetMapping("/{reportajeId}/fotografias/{fotografiaId}/archivo")
	public ResponseEntity<Resource> obtenerArchivo(@PathVariable("reportajeId") Long reportajeId,
			@PathVariable("fotografiaId") Long fotografiaId) {

		Resource recurso = fotografiaService.cargarArchivo(reportajeId, fotografiaId);

		String nombre = recurso.getFilename();
		MediaType tipo = MediaType.APPLICATION_OCTET_STREAM;

		if (nombre != null) {
			if (nombre.endsWith(".jpg")) {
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