package com.evagainzarain.portfolio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ContenidoSobreMiRequest(

		@NotBlank @Size(max = 80) String nombre,

		@NotBlank @Size(max = 120) String apellidos,

		@NotBlank @Size(max = 120) String detalle,

		@NotBlank @Size(max = 120) String titulo,

		@NotBlank @Size(max = 160) String tituloDestacado,

		@NotNull @Size(max = 1000) String introduccion,

		@NotNull @Size(max = 4000) String descripcion,

		@NotBlank @Size(max = 80) String textoEnlace,

		@NotNull @Size(max = 300) String textoAlternativo

) {
}