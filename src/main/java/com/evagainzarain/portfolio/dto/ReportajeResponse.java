package com.evagainzarain.portfolio.dto;

import com.evagainzarain.portfolio.model.Categoria;

public record ReportajeResponse(Long id, String titulo, String descripcion, Categoria categoria, boolean publicado) {
}