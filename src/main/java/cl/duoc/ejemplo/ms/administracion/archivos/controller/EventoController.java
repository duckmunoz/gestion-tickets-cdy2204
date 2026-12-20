package cl.duoc.ejemplo.ms.administracion.archivos.controller;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import cl.duoc.ejemplo.ms.administracion.archivos.service.EfsService;
import cl.duoc.ejemplo.ms.administracion.archivos.service.TicketService;

@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final TicketService tickets;
    private final EfsService efs;
    private final ObjectMapper mapper;

    public EventoController(
            TicketService tickets,
            EfsService efs,
            ObjectMapper mapper) {
        this.tickets = tickets;
        this.efs = efs;
        this.mapper = mapper;
    }

    public record Evento(
            String id,
            String nombre,
            String fecha,
            BigDecimal precio) {}

    public record NuevoEvento(
            String nombre,
            String fecha,
            BigDecimal precio) {}

    public record Compra(
            String eventoId,
            int cantidad) {}

    private Path catalogo() {
        return efs.obtenerDirectorio().toPath()
                .resolve("eventos.json");
    }

    private List<Evento> cargar() throws IOException {
        Path ruta = catalogo();

        if (!Files.exists(ruta)) {
            return new ArrayList<>(List.of(
                new Evento("1", "Festival de Musica",
                    "2027-01-15", new BigDecimal("15000")),
                new Evento("2", "Feria Tecnologica",
                    "2027-02-10", new BigDecimal("8000")),
                new Evento("3", "Concierto de Verano",
                    "2027-02-20", new BigDecimal("22000"))
            ));
        }

        return mapper.readValue(
            ruta.toFile(),
            new TypeReference<List<Evento>>() {});
    }

    @GetMapping
    public synchronized List<Evento> listar()
            throws IOException {
        return cargar();
    }

    @PostMapping
    public synchronized ResponseEntity<?> crear(
            @RequestBody NuevoEvento solicitud)
            throws IOException {

        if (solicitud.nombre() == null
                || solicitud.nombre().isBlank()
                || solicitud.precio() == null
                || solicitud.precio().signum() <= 0
                || solicitud.fecha() == null) {

            return ResponseEntity.badRequest()
                .body(Map.of("error", "Datos invalidos"));
        }

        try {
            LocalDate.parse(solicitud.fecha());
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Fecha invalida"));
        }

        Evento evento = new Evento(
            UUID.randomUUID().toString(),
            solicitud.nombre().trim(),
            solicitud.fecha(),
            solicitud.precio());

        List<Evento> eventos = cargar();
        eventos.add(evento);

        Files.createDirectories(catalogo().getParent());

        mapper.writerWithDefaultPrettyPrinter()
            .writeValue(catalogo().toFile(), eventos);

        return ResponseEntity.status(201).body(evento);
    }

    @PostMapping("/comprar")
    public ResponseEntity<?> comprar(
            @RequestBody Compra solicitud,
            @AuthenticationPrincipal Jwt jwt)
            throws IOException {

        if (solicitud.cantidad() <= 0
                || solicitud.cantidad() > 100) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "Cantidad invalida"));
        }

        Evento evento = listar().stream()
            .filter(e -> e.id().equals(solicitud.eventoId()))
            .findFirst().orElse(null);

        if (evento == null) {
            return ResponseEntity.notFound().build();
        }

        String usuario = jwt.getClaimAsString("oid");

        if (usuario == null || usuario.isBlank()) {
            usuario = jwt.getSubject();
        }

        BigDecimal total = evento.precio().multiply(
            BigDecimal.valueOf(solicitud.cantidad()));

        File archivo = tickets.generarTicket(
            evento.nombre(), usuario, solicitud.cantidad());

        return ResponseEntity.status(201).body(Map.of(
            "evento", evento.nombre(),
            "fecha", evento.fecha(),
            "usuario", usuario,
            "cantidad", solicitud.cantidad(),
            "precioUnitario", evento.precio(),
            "total", total,
            "archivo", archivo.getName(),
            "estado", "CONFIRMADO"
        ));
    }
}
