package com.evagainzarain.portfolio.controller;

import java.security.Principal;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SesionController {

	@GetMapping("/api/admin/sesion")
	public Map<String, String> obtenerSesion(Principal principal) {
		return Map.of("usuario", principal.getName());
	}
}