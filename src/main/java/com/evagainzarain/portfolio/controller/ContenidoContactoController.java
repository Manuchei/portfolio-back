package com.evagainzarain.portfolio.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.evagainzarain.portfolio.dto.ContenidoContactoRequest;
import com.evagainzarain.portfolio.dto.ContenidoContactoResponse;
import com.evagainzarain.portfolio.service.ContenidoContactoService;

import jakarta.validation.Valid;

@RestController
public class ContenidoContactoController {

	private final ContenidoContactoService service;

	public ContenidoContactoController(ContenidoContactoService service) {

		this.service = service;
	}

	@GetMapping("/api/contacto")
	public ResponseEntity<ContenidoContactoResponse> consultarPublico() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
	}

	@GetMapping("/api/admin/contacto")
	public ResponseEntity<ContenidoContactoResponse> consultarAdmin() {
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.consultar());
	}

	@PutMapping("/api/admin/contacto")
	public ContenidoContactoResponse actualizar(@Valid @RequestBody ContenidoContactoRequest request) {

		return service.actualizar(request);
	}
}