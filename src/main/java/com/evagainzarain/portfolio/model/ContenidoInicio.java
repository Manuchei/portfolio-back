package com.evagainzarain.portfolio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "contenido_inicio")
@Getter
@Setter
@NoArgsConstructor
public class ContenidoInicio {

	/*
	 * Solo habrá una configuración de Inicio. Su identificador será siempre 1.
	 */
	@Id
	private Long id = 1L;

	@Column(nullable = false, length = 80)
	private String etiqueta = "FOTOGRAFÍA";

	@Column(nullable = false, length = 120)
	private String titulo = "Eva Gainzarain";

	@Column(nullable = false, length = 500)
	private String descripcion = "Imágenes con identidad propia.";

	@Column(nullable = false, length = 80)
	private String textoEnlace = "Explorar portfolio";

	/*
	 * Nombre interno del archivo subido. Si es null, Angular utilizará
	 * /images/portada.png.
	 */
	@Column(length = 255)
	private String nombreArchivo;
}