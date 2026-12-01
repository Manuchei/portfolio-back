package com.evagainzarain.portfolio.service;

import java.io.IOException;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.evagainzarain.portfolio.dto.ContenidoInicioRequest;
import com.evagainzarain.portfolio.dto.ContenidoInicioResponse;
import com.evagainzarain.portfolio.model.ContenidoInicio;
import com.evagainzarain.portfolio.repository.ContenidoInicioRepository;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
public class ContenidoInicioService {

	private static final Logger log = LoggerFactory.getLogger(ContenidoInicioService.class);

	private static final Long ID_INICIO = 1L;

	private final ContenidoInicioRepository contenidoInicioRepository;
	private final AlmacenamientoService almacenamientoService;
	private final TransactionTemplate transactionTemplate;

	@PersistenceContext
	private EntityManager entityManager;

	public ContenidoInicioService(ContenidoInicioRepository contenidoInicioRepository,
			AlmacenamientoService almacenamientoService, PlatformTransactionManager transactionManager) {

		this.contenidoInicioRepository = contenidoInicioRepository;
		this.almacenamientoService = almacenamientoService;

		this.transactionTemplate = new TransactionTemplate(transactionManager);

		this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@PostConstruct
	public void inicializar() {
		transactionTemplate.executeWithoutResult(status -> {
			if (!contenidoInicioRepository.existsById(ID_INICIO)) {
				ContenidoInicio inicio = new ContenidoInicio();
				inicio.setId(ID_INICIO);

				contenidoInicioRepository.saveAndFlush(inicio);
			}
		});
	}

	@Transactional(readOnly = true)
	public ContenidoInicioResponse consultar() {
		return convertirAResponse(obtenerInicio());
	}

	public ContenidoInicioResponse actualizar(ContenidoInicioRequest request) {

		return Objects.requireNonNull(transactionTemplate.execute(status -> {
			ContenidoInicio inicio = obtenerConBloqueo();

			inicio.setEtiqueta(request.etiqueta().strip());
			inicio.setTitulo(request.titulo().strip());
			inicio.setDescripcion(request.descripcion().strip());
			inicio.setTextoEnlace(request.textoEnlace().strip());

			contenidoInicioRepository.flush();

			return convertirAResponse(inicio);
		}));
	}

	public ContenidoInicioResponse cambiarImagen(MultipartFile archivo) {

		String nombreNuevo = almacenamientoService.guardar(archivo);
		ResultadoCambioImagen resultado;

		try {
			resultado = Objects.requireNonNull(transactionTemplate.execute(status -> {
				ContenidoInicio inicio = obtenerConBloqueo();

				String nombreAnterior = inicio.getNombreArchivo();

				inicio.setNombreArchivo(nombreNuevo);

				contenidoInicioRepository.flush();

				return new ResultadoCambioImagen(nombreAnterior, convertirAResponse(inicio));
			}));
		} catch (RuntimeException e) {
			// Si no se confirma el cambio, conservamos la imagen anterior.
			eliminarArchivoSinInterrumpir(nombreNuevo);
			throw e;
		}

		// La base de datos ya referencia la fotografía nueva.
		if (resultado.nombreAnterior() != null && !resultado.nombreAnterior().equals(nombreNuevo)) {

			eliminarArchivoSinInterrumpir(resultado.nombreAnterior());
		}

		return resultado.contenido();
	}

	@Transactional(readOnly = true)
	public Resource cargarImagen() {
		ContenidoInicio inicio = obtenerInicio();

		if (inicio.getNombreArchivo() == null || inicio.getNombreArchivo().isBlank()) {

			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"Todavía no se ha configurado una fotografía de Inicio.");
		}

		return almacenamientoService.cargar(inicio.getNombreArchivo());
	}

	private ContenidoInicio obtenerInicio() {
		return contenidoInicioRepository.findById(ID_INICIO)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
						"La configuración de Inicio no está disponible."));
	}

	private ContenidoInicio obtenerConBloqueo() {
		ContenidoInicio inicio = entityManager.find(ContenidoInicio.class, ID_INICIO, LockModeType.PESSIMISTIC_WRITE);

		if (inicio == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La configuración de Inicio no está disponible.");
		}

		return inicio;
	}

	private ContenidoInicioResponse convertirAResponse(ContenidoInicio inicio) {

		String imagenUrl = null;

		if (inicio.getNombreArchivo() != null && !inicio.getNombreArchivo().isBlank()) {

			imagenUrl = "/api/inicio/imagen?version=" + inicio.getNombreArchivo();
		}

		return new ContenidoInicioResponse(inicio.getEtiqueta(), inicio.getTitulo(), inicio.getDescripcion(),
				inicio.getTextoEnlace(), imagenUrl);
	}

	private void eliminarArchivoSinInterrumpir(String nombreArchivo) {
		try {
			almacenamientoService.eliminar(nombreArchivo);
		} catch (IOException | RuntimeException e) {
			log.error("Queda pendiente eliminar el archivo de Inicio {}", nombreArchivo, e);
		}
	}

	private record ResultadoCambioImagen(String nombreAnterior, ContenidoInicioResponse contenido) {
	}
}