package com.evagainzarain.portfolio.service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.evagainzarain.portfolio.dto.FotografiaResponse;
import com.evagainzarain.portfolio.dto.FotografiaTextoAlternativoRequest;
import com.evagainzarain.portfolio.model.Fotografia;
import com.evagainzarain.portfolio.model.Reportaje;
import com.evagainzarain.portfolio.repository.FotografiaRepository;
import com.evagainzarain.portfolio.repository.ReportajeRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service
public class FotografiaService {

	private static final Logger log = LoggerFactory.getLogger(FotografiaService.class);

	private final FotografiaRepository fotografiaRepository;
	private final ReportajeRepository reportajeRepository;
	private final AlmacenamientoService almacenamientoService;
	private final TransactionTemplate transactionTemplate;

	@PersistenceContext
	private EntityManager entityManager;

	public FotografiaService(FotografiaRepository fotografiaRepository, ReportajeRepository reportajeRepository,
			AlmacenamientoService almacenamientoService, PlatformTransactionManager transactionManager) {

		this.fotografiaRepository = fotografiaRepository;
		this.reportajeRepository = reportajeRepository;
		this.almacenamientoService = almacenamientoService;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
	}

	public FotografiaResponse subir(Long reportajeId, MultipartFile archivo) {

		if (!reportajeRepository.existsById(reportajeId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El reportaje no existe.");
		}

		String nombreOriginal = obtenerNombreOriginal(archivo);
		String nombreArchivo = almacenamientoService.guardar(archivo);

		try {
			return transactionTemplate.execute(status -> {
				Reportaje reportaje = obtenerReportajeConBloqueo(reportajeId);

				List<Fotografia> fotografias = fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId);

				int siguienteOrden = fotografias.stream().mapToInt(Fotografia::getOrden).max().orElse(-1) + 1;

				Fotografia fotografia = new Fotografia();
				fotografia.setNombreArchivo(nombreArchivo);
				fotografia.setNombreOriginal(nombreOriginal);
				fotografia.setTextoAlternativo("");
				fotografia.setOrden(siguienteOrden);
				fotografia.setPortada(fotografias.isEmpty());
				fotografia.setReportaje(reportaje);

				Fotografia guardada = fotografiaRepository.saveAndFlush(fotografia);

				return convertirAResponse(guardada);
			});
		} catch (RuntimeException e) {
			try {
				almacenamientoService.eliminar(nombreArchivo);
			} catch (IOException limpiezaError) {
				log.error("No se pudo eliminar el archivo {} tras fallar el guardado", nombreArchivo, limpiezaError);
			}

			throw e;
		}
	}

	@Transactional
	public FotografiaResponse actualizarTextoAlternativo(Long reportajeId, Long fotografiaId,
			FotografiaTextoAlternativoRequest request) {

		Reportaje reportaje = obtenerReportajeConBloqueo(reportajeId);

		if (reportaje.isPublicado()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Vuelve el reportaje a borrador antes de editar sus fotografías.");
		}

		Fotografia fotografia = fotografiaRepository.findById(fotografiaId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no existe."));

		if (!fotografia.getReportaje().getId().equals(reportajeId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no pertenece al reportaje.");
		}

		String texto = request.textoAlternativo();

		if (texto == null || texto.length() > 300) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El texto alternativo admite hasta 300 caracteres.");
		}

		fotografia.setTextoAlternativo(texto.strip());

		Fotografia guardada = fotografiaRepository.saveAndFlush(fotografia);

		return convertirAResponse(guardada);
	}

	@Transactional
	public List<FotografiaResponse> cambiarPortada(Long reportajeId, Long fotografiaId) {

		obtenerReportajeConBloqueo(reportajeId);

		List<Fotografia> fotografias = fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId);

		boolean perteneceAlReportaje = fotografias.stream().anyMatch(foto -> foto.getId().equals(fotografiaId));

		if (!perteneceAlReportaje) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no existe en este reportaje.");
		}

		for (Fotografia fotografia : fotografias) {
			fotografia.setPortada(fotografia.getId().equals(fotografiaId));
		}

		fotografiaRepository.flush();

		return fotografias.stream().map(this::convertirAResponse).toList();
	}

	@Transactional
	public List<FotografiaResponse> mover(Long reportajeId, Long fotografiaId, String direccion) {

		if (!"ANTES".equals(direccion) && !"DESPUES".equals(direccion)) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La dirección debe ser ANTES o DESPUES.");
		}

		Reportaje reportaje = obtenerReportajeConBloqueo(reportajeId);

		if (reportaje.isPublicado()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Vuelve el reportaje a borrador antes de ordenar fotografías.");
		}

		List<Fotografia> fotografias = new ArrayList<>(
				fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId));

		int indiceActual = -1;

		for (int i = 0; i < fotografias.size(); i++) {
			if (fotografias.get(i).getId().equals(fotografiaId)) {
				indiceActual = i;
				break;
			}
		}

		if (indiceActual == -1) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no existe en este reportaje.");
		}

		int indiceDestino = "ANTES".equals(direccion) ? indiceActual - 1 : indiceActual + 1;

		if (indiceDestino >= 0 && indiceDestino < fotografias.size()) {
			Collections.swap(fotografias, indiceActual, indiceDestino);
		}

		for (int i = 0; i < fotografias.size(); i++) {
			fotografias.get(i).setOrden(i);
		}

		fotografiaRepository.flush();

		return fotografias.stream().map(this::convertirAResponse).toList();
	}

	public List<FotografiaResponse> eliminar(Long reportajeId, Long fotografiaId) {

		ResultadoEliminacion resultado = Objects.requireNonNull(transactionTemplate.execute(status -> {
			Reportaje reportaje = obtenerReportajeConBloqueo(reportajeId);

			if (reportaje.isPublicado()) {
				throw new ResponseStatusException(HttpStatus.CONFLICT,
						"Vuelve el reportaje a borrador antes de eliminar fotografías.");
			}

			List<Fotografia> fotografias = new ArrayList<>(
					fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId));

			Fotografia fotografia = fotografias.stream().filter(foto -> foto.getId().equals(fotografiaId)).findFirst()
					.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
							"La fotografía no existe en este reportaje."));

			String nombreArchivo = fotografia.getNombreArchivo();

			fotografias.remove(fotografia);
			fotografiaRepository.delete(fotografia);

			if (!fotografias.isEmpty()) {
				Fotografia portada = fotografias.stream().filter(Fotografia::isPortada).findFirst()
						.orElse(fotografias.get(0));

				for (int i = 0; i < fotografias.size(); i++) {
					Fotografia restante = fotografias.get(i);

					restante.setOrden(i);
					restante.setPortada(restante.getId().equals(portada.getId()));
				}
			}

			fotografiaRepository.flush();

			List<FotografiaResponse> restantes = fotografias.stream().map(this::convertirAResponse).toList();

			return new ResultadoEliminacion(nombreArchivo, restantes);
		}));

		try {
			almacenamientoService.eliminar(resultado.nombreArchivo());
		} catch (IOException | RuntimeException e) {
			log.error(
					"La fotografía {} del reportaje {} se eliminó de la base "
							+ "de datos, pero queda pendiente borrar el archivo {}",
					fotografiaId, reportajeId, resultado.nombreArchivo(), e);
		}

		return resultado.fotografias();
	}

	@Transactional(readOnly = true)
	public List<FotografiaResponse> listarPorReportaje(Long reportajeId) {
		if (!reportajeRepository.existsById(reportajeId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El reportaje no existe.");
		}

		return fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId).stream()
				.map(this::convertirAResponse).toList();
	}

	@Transactional(readOnly = true)
	public Resource cargarArchivo(Long reportajeId, Long fotografiaId) {

		Fotografia fotografia = fotografiaRepository.findById(fotografiaId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no existe."));

		if (!fotografia.getReportaje().getId().equals(reportajeId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no pertenece al reportaje.");
		}

		return almacenamientoService.cargar(fotografia.getNombreArchivo());
	}

	private Reportaje obtenerReportajeConBloqueo(Long reportajeId) {
		Reportaje reportaje = entityManager.find(Reportaje.class, reportajeId, LockModeType.PESSIMISTIC_WRITE);

		if (reportaje == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El reportaje no existe.");
		}

		return reportaje;
	}

	private String obtenerNombreOriginal(MultipartFile archivo) {
		String nombre = archivo.getOriginalFilename();

		if (nombre == null || nombre.isBlank()) {
			return "fotografia";
		}

		nombre = nombre.replace('\\', '/');
		nombre = nombre.substring(nombre.lastIndexOf('/') + 1);

		if (nombre.isBlank()) {
			return "fotografia";
		}

		if (nombre.length() > 255) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El nombre del archivo supera los 255 caracteres.");
		}

		return nombre;
	}

	private FotografiaResponse convertirAResponse(Fotografia fotografia) {
		return new FotografiaResponse(fotografia.getId(), fotografia.getNombreOriginal(),
				fotografia.getTextoAlternativo(), fotografia.getOrden(), fotografia.isPortada(),
				fotografia.getReportaje().getId());
	}

	private record ResultadoEliminacion(String nombreArchivo, List<FotografiaResponse> fotografias) {
	}
}