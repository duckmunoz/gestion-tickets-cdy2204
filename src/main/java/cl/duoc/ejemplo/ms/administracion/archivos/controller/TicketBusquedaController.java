package cl.duoc.ejemplo.ms.administracion.archivos.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import java.io.ByteArrayOutputStream;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;

import cl.duoc.ejemplo.ms.administracion.archivos.service.EfsService;

@RestController
@RequestMapping("/api/tickets")
public class TicketBusquedaController {

    private final EfsService efsService;

    public TicketBusquedaController(EfsService efsService) {
        this.efsService = efsService;
    }

    @GetMapping("/buscar")
    public ResponseEntity<?> descargar(
            @RequestParam(required = false) String usuario,
            @RequestParam(required = false) String evento)
            throws IOException {

        if ((usuario == null || usuario.isBlank()) &&
            (evento == null || evento.isBlank())) {
            return ResponseEntity.badRequest()
                .body("Debe indicar usuario o evento");
        }

        Path directorio = efsService.obtenerDirectorio().toPath();

        if (!Files.isDirectory(directorio)) {
            return ResponseEntity.notFound().build();
        }

        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        int encontrados = 0;

        try (var archivos = Files.list(directorio);
             var zip = new ZipOutputStream(salida)) {

            for (Path archivo : archivos
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString()
                    .matches("ticket-[0-9a-fA-F-]{36}\\.txt"))
                    .toList()) {

                List<String> lineas = Files.readAllLines(archivo);

                boolean coincideUsuario =
                    usuario == null || usuario.isBlank() ||
                    lineas.stream().anyMatch(l ->
                        l.equalsIgnoreCase("Usuario: " + usuario));

                boolean coincideEvento =
                    evento == null || evento.isBlank() ||
                    lineas.stream().anyMatch(l ->
                        l.equalsIgnoreCase("Evento: " + evento));

                if (coincideUsuario && coincideEvento) {
                    zip.putNextEntry(new ZipEntry(
                        archivo.getFileName().toString()));
                    Files.copy(archivo, zip);
                    zip.closeEntry();
                    encontrados++;
                }
            }
        }

        if (encontrados == 0) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=tickets.zip")
            .contentType(MediaType.parseMediaType("application/zip"))
            .body(salida.toByteArray());
    }
}