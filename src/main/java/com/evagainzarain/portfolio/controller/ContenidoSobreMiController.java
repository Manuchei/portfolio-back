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

import com.evagainzarain.portfolio.dto.ContenidoSobreMiRequest;
import com.evagainzarain.portfolio.dto.ContenidoSobreMiResponse;
import com.evagainzarain.portfolio.service.ContenidoSobreMiService;

import jakarta.validation.Valid;

@RestController
public class ContenidoSobreMiController {

	private final ContenidoSobreMiService service;

	public ContenidoSobreMiController(ContenidoSobreMiService service) {

		this.service = service;
	}

	@GetMapping("/api/sobre-mi")
	public ResponseEntity<ContenidoSobreMiResponse> consultarPublico() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
	}

	@GetMapping("/api/admin/sobre-mi")
	public ResponseEntity<ContenidoSobreMiResponse> consultarAdmin() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
	}

	@PutMapping("/api/admin/sobre-mi")
	public ContenidoSobreMiResponse actualizar(@Valid @RequestBody ContenidoSobreMiRequest request) {

		return service.actualizar(request);
	}

	@PostMapping(value = "/api/admin/sobre-mi/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ContenidoSobreMiResponse cambiarImagen(@RequestParam("archivo") MultipartFile archivo) {

		return service.cambiarImagen(archivo);
	}

	@GetMapping("/api/sobre-mi/imagen")
	public ResponseEntity<Resource> obtenerImagen() {
		Resource recurso = service.cargarImagen();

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