package com.evagainzarain.portfolio.service;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.evagainzarain.portfolio.dto.ReportajeRequest;
import com.evagainzarain.portfolio.dto.ReportajeResponse;
import com.evagainzarain.portfolio.model.Categoria;
import com.evagainzarain.portfolio.model.Fotografia;
import com.evagainzarain.portfolio.model.Reportaje;
import com.evagainzarain.portfolio.repository.FotografiaRepository;
import com.evagainzarain.portfolio.repository.ReportajeRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
@Transactional(readOnly = true)
public class ReportajeService {

	private static final Logger log = LoggerFactory.getLogger(ReportajeService.class);

	private final ReportajeRepository reportajeRepository;
	private final FotografiaRepository fotografiaRepository;
	private final AlmacenamientoService almacenamientoService;
	private final TransactionTemplate transactionTemplate;

	@PersistenceContext
	private EntityManager entityManager;

	public ReportajeService(ReportajeRepository reportajeRepository, FotografiaRepository fotografiaRepository,
			AlmacenamientoService almacenamientoService, PlatformTransactionManager transactionManager) {

		this.reportajeRepository = reportajeRepository;
		this.fotografiaRepository = fotografiaRepository;
		this.almacenamientoService = almacenamientoService;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
	}

	@Transactional
	public ReportajeResponse crear(ReportajeRequest request) {
		Reportaje reportaje = new Reportaje();

		aplicarDetalles(reportaje, request);
		reportaje.setPublicado(false);

		Reportaje guardado = reportajeRepository.save(reportaje);

		return convertirAResponse(guardado);
	}

	@Transactional
	public ReportajeResponse actualizarBorrador(Long id, ReportajeRequest request) {

		Reportaje reportaje = obtenerConBloqueo(id);

		if (reportaje.isPublicado()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo se pueden editar reportajes en borrador.");
		}

		aplicarDetalles(reportaje, request);

		Reportaje guardado = reportajeRepository.save(reportaje);

		return convertirAResponse(guardado);
	}

	@Transactional
	public ReportajeResponse publicar(Long id) {
		Reportaje reportaje = obtenerConBloqueo(id);

		// Repetir la petición devuelve el mismo resultado.
		if (reportaje.isPublicado()) {
			return convertirAResponse(reportaje);
		}

		if (reportaje.getTitulo() == null || reportaje.getTitulo().isBlank() || reportaje.getTitulo().length() > 120
				|| reportaje.getCategoria() == null) {

			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El reportaje necesita un título válido y una categoría.");
		}

		if (reportaje.getDescripcion() != null && reportaje.getDescripcion().length() > 2000) {

			throw new ResponseStatusException(HttpStatus.CONFLICT, "La descripción supera los 2000 caracteres.");
		}

		List<Fotografia> fotografias = fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(id);

		if (fotografias.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Sube al menos una fotografía antes de publicar.");
		}

		long totalPortadas = fotografias.stream().filter(Fotografia::isPortada).count();

		if (totalPortadas != 1) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El reportaje debe tener exactamente una fotografía de portada.");
		}

		reportaje.setPublicado(true);

		Reportaje guardado = reportajeRepository.save(reportaje);

		return convertirAResponse(guardado);
	}

	@Transactional
	public ReportajeResponse retirarPublicacion(Long id) {
		Reportaje reportaje = obtenerConBloqueo(id);

		reportaje.setPublicado(false);

		return convertirAResponse(reportajeRepository.save(reportaje));
	}

	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	public void eliminarBorrador(Long id) {

		List<String> nombresArchivos = Objects.requireNonNull(transactionTemplate.execute(status -> {
			Reportaje reportaje = obtenerConBloqueo(id);

			if (reportaje.isPublicado()) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Retira la publicación antes de eliminar el reportaje.");
			}

			List<Fotografia> fotografias = fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(id);

			List<String> archivos = fotografias.stream().map(Fotografia::getNombreArchivo).toList();

			// Primero se eliminan las fotografías para respetar
			// su relación con el reportaje.
			fotografiaRepository.deleteAll(fotografias);
			fotografiaRepository.flush();

			reportajeRepository.delete(reportaje);
			reportajeRepository.flush();

			return archivos;
		}));

		// La transacción ya se ha confirmado.
		// Si falla la base de datos, no se llega a borrar ningún archivo.
		for (String nombreArchivo : nombresArchivos) {
			try {
				almacenamientoService.eliminar(nombreArchivo);
			} catch (IOException | RuntimeException e) {
				log.error("El reportaje {} se eliminó de la base de datos, "
						+ "pero queda pendiente borrar el archivo {}", id, nombreArchivo, e);
			}
		}
	}

	public List<ReportajeResponse> listarPublicados(Categoria categoria) {
		List<Reportaje> reportajes;

		if (categoria == null) {
			reportajes = reportajeRepository.findByPublicadoTrueOrderByIdDesc();
		} else {
			reportajes = reportajeRepository.findByPublicadoTrueAndCategoriaOrderByIdDesc(categoria);
		}

		return reportajes.stream().map(this::convertirAResponse).toList();
	}

	public List<ReportajeResponse> listarBorradores() {
		return reportajeRepository.findByPublicadoFalseOrderByIdDesc().stream().map(this::convertirAResponse).toList();
	}

	private Reportaje obtenerConBloqueo(Long id) {
		Reportaje reportaje = entityManager.find(Reportaje.class, id, LockModeType.PESSIMISTIC_WRITE);

		if (reportaje == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El reportaje no existe.");
		}

		return reportaje;
	}

	private void aplicarDetalles(Reportaje reportaje, ReportajeRequest request) {

		reportaje.setTitulo(request.titulo().strip());
		reportaje.setDescripcion(request.descripcion() == null ? null : request.descripcion().strip());
		reportaje.setCategoria(request.categoria());
	}

	private ReportajeResponse convertirAResponse(Reportaje reportaje) {
		return new ReportajeResponse(reportaje.getId(), reportaje.getTitulo(), reportaje.getDescripcion(),
				reportaje.getCategoria(), reportaje.isPublicado());
	}
}