
package cl.duoc.ejemplo.ms.administracion.archivos.dto;

public record TicketMessage(
        String nombreArchivo,
        String evento,
        String usuario,
        int cantidad,
        String fecha,
        String estado) {
}
