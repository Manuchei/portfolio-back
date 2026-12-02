package com.evagainzarain.portfolio.service;

import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.evagainzarain.portfolio.dto.ContenidoContactoRequest;
import com.evagainzarain.portfolio.dto.ContenidoContactoResponse;
import com.evagainzarain.portfolio.model.ContenidoContacto;
import com.evagainzarain.portfolio.repository.ContenidoContactoRepository;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
public class ContenidoContactoService {

	private static final Long ID_CONTENIDO = 1L;

	private final ContenidoContactoRepository repository;
	private final TransactionTemplate transactionTemplate;

	@PersistenceContext
	private EntityManager entityManager;

	public ContenidoContactoService(ContenidoContactoRepository repository,
			PlatformTransactionManager transactionManager) {

		this.repository = repository;

		this.transactionTemplate = new TransactionTemplate(transactionManager);

		this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}

	@PostConstruct
	public void inicializar() {
		transactionTemplate.executeWithoutResult(status -> {
			if (!repository.existsById(ID_CONTENIDO)) {
				ContenidoContacto contenido = new ContenidoContacto();
				contenido.setId(ID_CONTENIDO);

				repository.saveAndFlush(contenido);
			}
		});
	}

	@Transactional(readOnly = true)
	public ContenidoContactoResponse consultar() {
		ContenidoContacto contenido = repository.findById(ID_CONTENIDO).orElseThrow(this::noEncontrado);

		return convertirAResponse(contenido);
	}

	public ContenidoContactoResponse actualizar(ContenidoContactoRequest request) {

		return Objects.requireNonNull(transactionTemplate.execute(status -> {
			ContenidoContacto contenido = obtenerConBloqueo();

			contenido.setTitulo(request.titulo().strip());

			contenido.setTituloDestacado(request.tituloDestacado().strip());

			contenido.setIntroduccion(request.introduccion().strip());

			contenido.setEmail(request.email().strip());
			contenido.setTelefono(request.telefono().strip());
			contenido.setInstagram(request.instagram().strip());

			contenido.setDetalleEmail(request.detalleEmail().strip());

			contenido.setDetalleTelefono(request.detalleTelefono().strip());

			contenido.setDetalleInstagram(request.detalleInstagram().strip());

			contenido.setFirma(request.firma().strip());

			contenido.setDetallePie(request.detallePie().strip());

			repository.flush();

			return convertirAResponse(contenido);
		}));
	}

	private ContenidoContacto obtenerConBloqueo() {
		ContenidoContacto contenido = entityManager.find(ContenidoContacto.class, ID_CONTENIDO,
				LockModeType.PESSIMISTIC_WRITE);

		if (contenido == null) {
			throw noEncontrado();
		}

		return contenido;
	}

	private ResponseStatusException noEncontrado() {
		return new ResponseStatusException(HttpStatus.NOT_FOUND, "El contenido de Contacto no está disponible.");
	}

	private ContenidoContactoResponse convertirAResponse(ContenidoContacto contenido) {

		return new ContenidoContactoResponse(contenido.getTitulo(), contenido.getTituloDestacado(),
				contenido.getIntroduccion(), contenido.getEmail(), contenido.getTelefono(), contenido.getInstagram(),
				contenido.getDetalleEmail(), contenido.getDetalleTelefono(), contenido.getDetalleInstagram(),
				contenido.getFirma(), contenido.getDetallePie());
	}
}