package com.evagainzarain.portfolio.controller;

import java.util.Locale;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.evagainzarain.portfolio.dto.ContenidoInicioRequest;
import com.evagainzarain.portfolio.dto.ContenidoInicioResponse;
import com.evagainzarain.portfolio.service.ContenidoInicioService;

import jakarta.validation.Valid;

@RestController
public class ContenidoInicioController {

	private final ContenidoInicioService contenidoInicioService;

	public ContenidoInicioController(ContenidoInicioService contenidoInicioService) {

		this.contenidoInicioService = contenidoInicioService;
	}

	@GetMapping("/api/inicio")
	public ResponseEntity<ContenidoInicioResponse> consultarPublico() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(contenidoInicioService.consultar());
	}

	@GetMapping("/api/admin/inicio")
	public ResponseEntity<ContenidoInicioResponse> consultarAdmin() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(contenidoInicioService.consultar());
	}

	@PutMapping("/api/admin/inicio")
	public ContenidoInicioResponse actualizar(@Valid @RequestBody ContenidoInicioRequest request) {

		return contenidoInicioService.actualizar(request);
	}

	@PostMapping(value = "/api/admin/inicio/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ContenidoInicioResponse cambiarImagen(@RequestParam("archivo") MultipartFile archivo) {

		return contenidoInicioService.cambiarImagen(archivo);
	}

	@GetMapping("/api/inicio/imagen")
	public ResponseEntity<Resource> obtenerImagen() {
		Resource recurso = contenidoInicioService.cargarImagen();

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