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

import com.evagainzarain.portfolio.dto.ContenidoSobreMiRequest;
import com.evagainzarain.portfolio.dto.ContenidoSobreMiResponse;
import com.evagainzarain.portfolio.model.ContenidoSobreMi;
import com.evagainzarain.portfolio.repository.ContenidoSobreMiRepository;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
public class ContenidoSobreMiService {

	private static final Logger log = LoggerFactory.getLogger(ContenidoSobreMiService.class);

	private static final Long ID_CONTENIDO = 1L;

	private final ContenidoSobreMiRepository repository;
	private final AlmacenamientoService almacenamientoService;
	private final TransactionTemplate transactionTemplate;

	@PersistenceContext
	private EntityManager entityManager;

	public ContenidoSobreMiService(ContenidoSobreMiRepository repository, AlmacenamientoService almacenamientoService,
			PlatformTransactionManager transactionManager) {

		this.repository = repository;
		this.almacenamientoService = almacenamientoService;

		this.transactionTemplate = new TransactionTemplate(transactionManager);

		this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@PostConstruct
	public void inicializar() {
		transactionTemplate.executeWithoutResult(status -> {
			if (!repository.existsById(ID_CONTENIDO)) {
				ContenidoSobreMi contenido = new ContenidoSobreMi();
				contenido.setId(ID_CONTENIDO);

				repository.saveAndFlush(contenido);
			}
		});
	}

	@Transactional(readOnly = true)
	public ContenidoSobreMiResponse consultar() {
		return convertirAResponse(obtenerContenido());
	}

	public ContenidoSobreMiResponse actualizar(ContenidoSobreMiRequest request) {

		return Objects.requireNonNull(transactionTemplate.execute(status -> {
			ContenidoSobreMi contenido = obtenerConBloqueo();

			contenido.setNombre(request.nombre().strip());
			contenido.setApellidos(request.apellidos().strip());
			contenido.setDetalle(request.detalle().strip());
			contenido.setTitulo(request.titulo().strip());

			contenido.setTituloDestacado(request.tituloDestacado().strip());

			contenido.setIntroduccion(request.introduccion().strip());

			contenido.setDescripcion(request.descripcion().strip());

			contenido.setTextoEnlace(request.textoEnlace().strip());

			contenido.setTextoAlternativo(request.textoAlternativo().strip());

			repository.flush();

			return convertirAResponse(contenido);
		}));
	}

	public ContenidoSobreMiResponse cambiarImagen(MultipartFile archivo) {

		String nombreNuevo = almacenamientoService.guardar(archivo);
		ResultadoCambioImagen resultado;

		try {
			resultado = Objects.requireNonNull(transactionTemplate.execute(status -> {
				ContenidoSobreMi contenido = obtenerConBloqueo();

				String nombreAnterior = contenido.getNombreArchivo();

				contenido.setNombreArchivo(nombreNuevo);

				repository.flush();

				return new ResultadoCambioImagen(nombreAnterior, convertirAResponse(contenido));
			}));
		} catch (RuntimeException e) {
			eliminarArchivoSinInterrumpir(nombreNuevo);
			throw e;
		}

		// La transacción ya ha confirmado la fotografía nueva.
		if (resultado.nombreAnterior() != null && !resultado.nombreAnterior().equals(nombreNuevo)) {

			eliminarArchivoSinInterrumpir(resultado.nombreAnterior());
		}

		return resultado.contenido();
	}

	@Transactional(readOnly = true)
	public Resource cargarImagen() {
		ContenidoSobreMi contenido = obtenerContenido();

		if (contenido.getNombreArchivo() == null || contenido.getNombreArchivo().isBlank()) {

			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"Todavía no se ha configurado una fotografía de Sobre mí.");
		}

		return almacenamientoService.cargar(contenido.getNombreArchivo());
	}

	private ContenidoSobreMi obtenerContenido() {
		return repository.findById(ID_CONTENIDO).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
				"El contenido de Sobre mí no está disponible."));
	}

	private ContenidoSobreMi obtenerConBloqueo() {
		ContenidoSobreMi contenido = entityManager.find(ContenidoSobreMi.class, ID_CONTENIDO,
				LockModeType.PESSIMISTIC_WRITE);

		if (contenido == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El contenido de Sobre mí no está disponible.");
		}

		return contenido;
	}

	private ContenidoSobreMiResponse convertirAResponse(ContenidoSobreMi contenido) {

		String imagenUrl = null;

		if (contenido.getNombreArchivo() != null && !contenido.getNombreArchivo().isBlank()) {

			imagenUrl = "/api/sobre-mi/imagen?version=" + contenido.getNombreArchivo();
		}

		return new ContenidoSobreMiResponse(contenido.getNombre(), contenido.getApellidos(), contenido.getDetalle(),
				contenido.getTitulo(), contenido.getTituloDestacado(), contenido.getIntroduccion(),
				contenido.getDescripcion(), contenido.getTextoEnlace(), contenido.getTextoAlternativo(), imagenUrl);
	}

	private void eliminarArchivoSinInterrumpir(String nombreArchivo) {

		try {
			almacenamientoService.eliminar(nombreArchivo);
		} catch (IOException | RuntimeException e) {
			log.error("Queda pendiente eliminar el archivo de Sobre mí {}", nombreArchivo, e);
		}
	}

	private record ResultadoCambioImagen(String nombreAnterior, ContenidoSobreMiResponse contenido) {
	}
}