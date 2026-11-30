package com.evagainzarain.portfolio.dto;

import com.evagainzarain.portfolio.model.Categoria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportajeRequest(

		@NotBlank(message = "El título es obligatorio") @Size(max = 120, message = "El título no puede superar los 120 caracteres") String titulo,

		@Size(max = 2000, message = "La descripción no puede superar los 2000 caracteres") String descripcion,

		@NotNull(message = "La categoría es obligatoria") Categoria categoria

) {
}