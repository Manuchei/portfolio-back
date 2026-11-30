package com.evagainzarain.portfolio.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fotografias")
@Getter
@Setter
@NoArgsConstructor
public class Fotografia {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 255)
	private String nombreArchivo;

	@Column(nullable = false, length = 255)
	private String nombreOriginal;

	@Column(length = 300)
	private String textoAlternativo;

	@Column(nullable = false)
	private int orden;

	@Column(nullable = false)
	private boolean portada = false;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "reportaje_id", nullable = false)
	private Reportaje reportaje;
}