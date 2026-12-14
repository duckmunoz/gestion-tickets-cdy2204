
package cl.duoc.ejemplo.ms.administracion.archivos.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "TICKETS_PROCESADOS")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketProcesado {

    @Id
    @Column(name = "NOMBRE_ARCHIVO", length = 100)
    private String nombreArchivo;

    @Column(nullable = false)
    private String evento;

    @Column(nullable = false)
    private String usuario;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(nullable = false)
    private String fecha;

    @Column(nullable = false)
    private String estado;
}
