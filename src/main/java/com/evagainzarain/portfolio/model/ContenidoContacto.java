package com.evagainzarain.portfolio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "contenido_contacto")
@Getter
@Setter
@NoArgsConstructor
public class ContenidoContacto {

	@Id
	private Long id = 1L;

	@Column(nullable = false, length = 120)
	private String titulo = "Cada historia empieza";

	@Column(nullable = false, length = 160)
	private String tituloDestacado = "con una conversación.";

	@Column(nullable = false, length = 500)
	private String introduccion = "Cuéntame qué tienes en mente.";

	@Column(nullable = false, length = 254)
	private String email = "evagainza@hotmail.com";

	@Column(nullable = false, length = 30)
	private String telefono = "+34 604 06 61 49";

	@Column(nullable = false, length = 30)
	private String instagram = "gainzaphoto";

	@Column(nullable = false, length = 200)
	private String detalleEmail = "Hablemos de tu próximo proyecto";

	@Column(nullable = false, length = 200)
	private String detalleTelefono = "Una conversación para empezar";

	@Column(nullable = false, length = 200)
	private String detalleInstagram = "Mi fotografía en Instagram";

	@Column(nullable = false, length = 120)
	private String firma = "Eva Gainzarain";

	@Column(nullable = false, length = 120)
	private String detallePie = "FOTOGRAFÍA · GALICIA";
}