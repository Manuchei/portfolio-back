package com.evagainzarain.portfolio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "contenido_sobre_mi")
@Getter
@Setter
@NoArgsConstructor
public class ContenidoSobreMi {

	@Id
	private Long id = 1L;

	@Column(nullable = false, length = 80)
	private String nombre = "Eva";

	@Column(nullable = false, length = 120)
	private String apellidos = "Gainzarain";

	@Column(nullable = false, length = 120)
	private String detalle = "FOTÓGRAFA · GALICIA";

	@Column(nullable = false, length = 120)
	private String titulo = "Imágenes con";

	@Column(nullable = false, length = 160)
	private String tituloDestacado = "identidad propia.";

	@Column(nullable = false, length = 1000)
	private String introduccion = "Soy fotógrafa especializada en crear imágenes " + "con identidad propia.";

	@Column(nullable = false, length = 4000)
	private String descripcion = "Mi trabajo se caracteriza por una estética cuidada, "
			+ "atención al detalle y una narrativa visual clara. " + "Cada proyecto es una oportunidad para contar "
			+ "una historia única.";

	@Column(nullable = false, length = 80)
	private String textoEnlace = "Hablemos de tu proyecto";

	@Column(nullable = false, length = 300)
	private String textoAlternativo = "Retrato de Eva Gainzarain";

	@Column(length = 255)
	private String nombreArchivo;
}