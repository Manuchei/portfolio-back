package com.evagainzarain.portfolio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContenidoInicioRequest(

		@NotBlank(message = "Introduce la etiqueta.") @Size(max = 80, message = "La etiqueta admite hasta 80 caracteres.") String etiqueta,

		@NotBlank(message = "Introduce el título.") @Size(max = 120, message = "El título admite hasta 120 caracteres.") String titulo,

		@NotNull(message = "La descripción no puede ser null.") @Size(max = 500, message = "La descripción admite hasta 500 caracteres.") String descripcion,

		@NotBlank(message = "Introduce el texto del enlace.") @Size(max = 80, message = "El texto del enlace admite hasta 80 caracteres.") String textoEnlace

) {
}