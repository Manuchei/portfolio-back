package com.evagainzarain.portfolio.dto;

public record FotografiaResponse(Long id, String nombreOriginal, String textoAlternativo, int orden, boolean portada,
		Long reportajeId) {
}