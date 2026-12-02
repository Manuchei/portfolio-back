package com.evagainzarain.portfolio.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ContenidoContactoRequest(

		@NotBlank @Size(max = 120) String titulo,

		@NotBlank @Size(max = 160) String tituloDestacado,

		@NotNull @Size(max = 500) String introduccion,

		@NotBlank @Email @Size(max = 254) String email,

		@NotBlank @Size(max = 30) @Pattern(regexp = "^\\+?(?:[ ()-]*[0-9]){7,15}[ ()-]*$", message = "Introduce un teléfono válido de entre 7 y 15 dígitos.") String telefono,

		@NotBlank @Size(max = 30) @Pattern(regexp = "^[A-Za-z0-9._]{1,30}$", message = "Introduce el usuario de Instagram sin @ ni URL.") String instagram,

		@NotNull @Size(max = 200) String detalleEmail,

		@NotNull @Size(max = 200) String detalleTelefono,

		@NotNull @Size(max = 200) String detalleInstagram,

		@NotBlank @Size(max = 120) String firma,

		@NotNull @Size(max = 120) String detallePie

) {
}