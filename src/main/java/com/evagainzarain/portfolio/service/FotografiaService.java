package com.evagainzarain.portfolio.service;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.evagainzarain.portfolio.dto.FotografiaResponse;
import com.evagainzarain.portfolio.model.Fotografia;
import com.evagainzarain.portfolio.model.Reportaje;
import com.evagainzarain.portfolio.repository.FotografiaRepository;
import com.evagainzarain.portfolio.repository.ReportajeRepository;

@Service
public class FotografiaService {

	private static final Logger log = LoggerFactory.getLogger(FotografiaService.class);

	private final FotografiaRepository fotografiaRepository;
	private final ReportajeRepository reportajeRepository;
	private final AlmacenamientoService almacenamientoService;
	private final TransactionTemplate transactionTemplate;

	public FotografiaService(FotografiaRepository fotografiaRepository, ReportajeRepository reportajeRepository,
			AlmacenamientoService almacenamientoService,
			org.springframework.transaction.PlatformTransactionManager transactionManager) {

		this.fotografiaRepository = fotografiaRepository;
		this.reportajeRepository = reportajeRepository;
		this.almacenamientoService = almacenamientoService;
		this.transactionTemplate = new TransactionTemplate(transactionManager);
	}

	public FotografiaResponse subir(Long reportajeId, MultipartFile archivo) {

		if (!reportajeRepository.existsById(reportajeId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El reportaje no existe");
		}

		String nombreOriginal = obtenerNombreOriginal(archivo);
		String nombreArchivo = almacenamientoService.guardar(archivo);

		try {
			return transactionTemplate.execute(status -> {
				Reportaje reportaje = reportajeRepository.findById(reportajeId)
						.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El reportaje no existe"));

				int siguienteOrden = fotografiaRepository.findByReportaje_IdOrderByOrdenAscIdAsc(reportajeId).stream()
						.mapToInt(Fotografia::getOrden).max().orElse(-1) + 1;

				Fotografia fotografia = new Fotografia();

				fotografia.setNombreArchivo(nombreArchivo);
				fotografia.setNombreOriginal(nombreOriginal);
				fotografia.setTextoAlternativo("");
				fotografia.setOrden(siguienteOrden);
				fotografia.setPortada(fotografiaRepository.countByReportaje_Id(reportajeId) == 0);
				fotografia.setReportaje(reportaje);

				Fotografia guardada = fotografiaRepository.saveAndFlush(fotografia);

				return new FotografiaResponse(guardada.getId(), guardada.getNombreOriginal(),
						guardada.getTextoAlternativo(), guardada.getOrden(), guardada.isPortada(), reportajeId);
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
					"El nombre del archivo supera los 255 caracteres");
		}

		return nombre;
	}
}