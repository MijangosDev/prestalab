package com.prestalab.equipo;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.prestalab.comun.SolicitudInvalidaException;

/**
 * Guarda las fotos de los equipos en disco con un nombre aleatorio.
 * El tipo se detecta por el contenido del archivo (no por su extensión).
 */
@Component
public class AlmacenFotos {

    private static final Logger log = LoggerFactory.getLogger(AlmacenFotos.class);

    private final Path directorio;

    public AlmacenFotos(@Value("${app.fotos.directorio}") String directorio) {
        this.directorio = Paths.get(directorio).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directorio);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear la carpeta de fotos " + this.directorio, e);
        }
    }

    /** Valida y guarda la imagen; devuelve el nombre con el que quedó guardada. */
    public String guardar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new SolicitudInvalidaException("El archivo está vacío");
        }
        try {
            byte[] bytes = archivo.getBytes();
            String extension = extensionPorContenido(bytes);
            if (extension == null) {
                throw new SolicitudInvalidaException("Solo se aceptan imágenes JPG, PNG o WEBP");
            }
            String nombre = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Files.write(ruta(nombre), bytes, StandardOpenOption.CREATE_NEW);
            return nombre;
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar la foto", e);
        }
    }

    public void eliminar(String nombre) {
        if (nombre == null) {
            return;
        }
        try {
            Files.deleteIfExists(ruta(nombre));
        } catch (IOException e) {
            log.warn("No se pudo borrar la foto {}: {}", nombre, e.getMessage());
        }
    }

    /** Ruta del archivo, sin permitir salir de la carpeta de fotos. */
    public Path ruta(String nombre) {
        Path ruta = directorio.resolve(nombre).normalize();
        if (!ruta.startsWith(directorio)) {
            throw new SolicitudInvalidaException("Nombre de archivo no válido");
        }
        return ruta;
    }

    public static MediaType tipo(String nombre) {
        if (nombre.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (nombre.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.IMAGE_JPEG;
    }

    /** Revisa los primeros bytes ("firma") del archivo. */
    static String extensionPorContenido(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        return null;
    }
}
