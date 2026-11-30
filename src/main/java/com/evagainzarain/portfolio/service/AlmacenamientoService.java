package com.evagainzarain.portfolio.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlmacenamientoService {

	private static final int MAX_BYTES = 10 * 1024 * 1024;

	private final Path directorio;

	public AlmacenamientoService(@Value("${portfolio.storage.directory}") String ruta) throws IOException {

		this.directorio = Path.of(ruta).toAbsolutePath().normalize();

		Files.createDirectories(this.directorio);
	}

	public String guardar(MultipartFile archivo) {
		if (archivo.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fotografía está vacía");
		}

		if (archivo.getSize() > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La fotografía supera los 10 MB");
		}

		byte[] contenido;

		try (InputStream entrada = archivo.getInputStream()) {
			contenido = entrada.readNBytes(MAX_BYTES + 1);
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la fotografía", e);
		}

		if (contenido.length > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La fotografía supera los 10 MB");
		}

		String extension = detectarExtension(contenido);
		String nombre = UUID.randomUUID() + extension;
		Path destino = directorio.resolve(nombre);

		try {
			Files.write(destino, contenido, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la fotografía", e);
		}

		return nombre;
	}

	private String detectarExtension(byte[] datos) {
		if (coincide(datos, 0, 0xFF, 0xD8, 0xFF)) {
			return ".jpg";
		}

		if (coincide(datos, 0, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) {
			return ".png";
		}

		if (coincide(datos, 0, 0x52, 0x49, 0x46, 0x46) && coincide(datos, 8, 0x57, 0x45, 0x42, 0x50)) {
			return ".webp";
		}

		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo debe ser JPG, PNG o WebP");
	}

	private boolean coincide(byte[] datos, int inicio, int... firma) {

		if (datos.length < inicio + firma.length) {
			return false;
		}

		for (int i = 0; i < firma.length; i++) {
			if ((datos[inicio + i] & 0xFF) != firma[i]) {
				return false;
			}
		}

		return true;
	}

	public void eliminar(String nombreArchivo) throws IOException {
		Path destino = directorio.resolve(nombreArchivo).normalize();

		if (!destino.getParent().equals(directorio)) {
			throw new IllegalArgumentException("Nombre de archivo no valido");
		}

		Files.deleteIfExists(destino);
	}
}