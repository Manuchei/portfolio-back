package com.evagainzarain.portfolio.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import net.coobird.thumbnailator.Thumbnails;

@Service
public class AlmacenamientoService {

	private static final Logger log = LoggerFactory.getLogger(AlmacenamientoService.class);

	private static final int MAX_BYTES = 10 * 1024 * 1024;
	private static final int LADO_MINIATURA = 960;
	private static final double CALIDAD_MINIATURA = 0.82;

	// Evita decodificar imágenes de dimensiones desproporcionadas.
	private static final long MAX_PIXELES_MINIATURA = 60_000_000L;

	private final Path directorio;
	private final Path directorioMiniaturas;

	public AlmacenamientoService(@Value("${portfolio.storage.directory}") String ruta) throws IOException {

		this.directorio = Path.of(ruta).toAbsolutePath().normalize();
		this.directorioMiniaturas = directorio.resolve("miniaturas");

		Files.createDirectories(directorio);
		Files.createDirectories(directorioMiniaturas);
	}

	public String guardar(MultipartFile archivo) {
		if (archivo.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fotografía está vacía.");
		}

		if (archivo.getSize() > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La fotografía supera los 10 MB.");
		}

		byte[] contenido;

		try (InputStream entrada = archivo.getInputStream()) {
			contenido = entrada.readNBytes(MAX_BYTES + 1);
		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la fotografía.", e);
		}

		if (contenido.length == 0) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fotografía está vacía.");
		}

		if (contenido.length > MAX_BYTES) {
			throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La fotografía supera los 10 MB.");
		}

		String extension = detectarExtension(contenido);
		String nombre = UUID.randomUUID() + extension;
		Path destino = resolverOriginal(nombre);

		try {
			Files.write(destino, contenido, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
		} catch (IOException e) {
			try {
				Files.deleteIfExists(destino);
			} catch (IOException limpiezaError) {
				e.addSuppressed(limpiezaError);
			}

			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la fotografía.", e);
		}

		return nombre;
	}

	public Resource cargar(String nombreArchivo) {
		return cargarRecurso(resolverOriginal(nombreArchivo));
	}

	/*
	 * El bloqueo evita que dos peticiones generen la misma miniatura
	 * simultáneamente dentro de esta instancia de la aplicación. También coordina
	 * la generación con eliminar().
	 */
	public synchronized Resource cargarMiniatura(String nombreArchivo) {
		Path original = resolverOriginal(nombreArchivo);

		// Comprueba que el original sigue existiendo.
		Resource recursoOriginal = cargarRecurso(original);

		Path miniatura = directorioMiniaturas.resolve(nombreArchivo + ".mini-v1.jpg");

		Path temporal = null;

		try {
			if (!Files.isRegularFile(miniatura)) {
				Files.createDirectories(directorioMiniaturas);

				Dimensiones dimensiones = leerDimensiones(original);

				long pixeles = (long) dimensiones.ancho() * dimensiones.alto();

				if (pixeles > MAX_PIXELES_MINIATURA) {
					log.warn(
							"Se entrega el original {} porque supera " + "el límite de píxeles para generar miniaturas",
							nombreArchivo);

					return recursoOriginal;
				}

				Thumbnails.Builder<?> constructor = Thumbnails.of(original.toFile());

				if (dimensiones.ancho() > LADO_MINIATURA || dimensiones.alto() > LADO_MINIATURA) {

					constructor.size(LADO_MINIATURA, LADO_MINIATURA);
				} else {
					constructor.scale(1.0);
				}

				BufferedImage reducida = constructor.useExifOrientation(true).asBufferedImage();

				/*
				 * JPEG no admite transparencia. Las zonas transparentes se componen sobre
				 * blanco.
				 */
				BufferedImage jpeg = new BufferedImage(reducida.getWidth(), reducida.getHeight(),
						BufferedImage.TYPE_INT_RGB);

				Graphics2D graficos = jpeg.createGraphics();

				try {
					graficos.setColor(Color.WHITE);
					graficos.fillRect(0, 0, jpeg.getWidth(), jpeg.getHeight());

					graficos.drawImage(reducida, 0, 0, null);
				} finally {
					graficos.dispose();
				}

				temporal = Files.createTempFile(directorioMiniaturas, "miniatura-", ".jpg");

				Thumbnails.of(jpeg).scale(1.0).outputFormat("jpg").outputQuality(CALIDAD_MINIATURA)
						.toFile(temporal.toFile());

				try {
					Files.move(temporal, miniatura, StandardCopyOption.ATOMIC_MOVE,
							StandardCopyOption.REPLACE_EXISTING);
				} catch (AtomicMoveNotSupportedException e) {
					Files.move(temporal, miniatura, StandardCopyOption.REPLACE_EXISTING);
				}
			}

			// No enviamos una copia que pese más que el original.
			if (Files.size(miniatura) >= Files.size(original)) {
				return recursoOriginal;
			}

			return cargarRecurso(miniatura);

		} catch (IOException | RuntimeException e) {
			log.warn("No se pudo generar o cargar la miniatura de {}. " + "Se entrega el original.", nombreArchivo, e);

			return recursoOriginal;
		} finally {
			if (temporal != null) {
				try {
					Files.deleteIfExists(temporal);
				} catch (IOException e) {
					log.warn("No se pudo eliminar el archivo temporal {}", temporal, e);
				}
			}
		}
	}

	public synchronized void eliminar(String nombreArchivo) throws IOException {

		Path original = resolverOriginal(nombreArchivo);

		Path miniatura = directorioMiniaturas.resolve(nombreArchivo + ".mini-v1.jpg");

		Files.deleteIfExists(original);
		Files.deleteIfExists(miniatura);
	}

	private Path resolverOriginal(String nombreArchivo) {
		if (nombreArchivo == null || nombreArchivo.isBlank() || nombreArchivo.contains("/")
				|| nombreArchivo.contains("\\")) {

			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo no válido.");
		}

		Path archivo = directorio.resolve(nombreArchivo).normalize();

		if (!directorio.equals(archivo.getParent())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo no válido.");
		}

		return archivo;
	}

	private Resource cargarRecurso(Path archivo) {
		try {
			Resource recurso = new UrlResource(archivo.toUri());

			if (!Files.isRegularFile(archivo) || !recurso.isReadable()) {
				throw new ResponseStatusException(HttpStatus.NOT_FOUND, "La fotografía no existe.");
			}

			return recurso;

		} catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la fotografía.", e);
		}
	}

	private Dimensiones leerDimensiones(Path archivo) throws IOException {

		try (ImageInputStream entrada = ImageIO.createImageInputStream(archivo.toFile())) {

			if (entrada == null) {
				throw new IOException("No se pudo abrir la imagen para leer sus dimensiones.");
			}

			Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);

			if (!lectores.hasNext()) {
				throw new IOException("No hay un lector disponible para esta imagen.");
			}

			ImageReader lector = lectores.next();

			try {
				lector.setInput(entrada, true, true);

				int ancho = lector.getWidth(0);
				int alto = lector.getHeight(0);

				if (ancho <= 0 || alto <= 0) {
					throw new IOException("Las dimensiones de la imagen no son válidas.");
				}

				return new Dimensiones(ancho, alto);
			} finally {
				lector.dispose();
			}
		}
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

		throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo debe ser JPG, PNG o WebP.");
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

	private record Dimensiones(int ancho, int alto) {
	}
}