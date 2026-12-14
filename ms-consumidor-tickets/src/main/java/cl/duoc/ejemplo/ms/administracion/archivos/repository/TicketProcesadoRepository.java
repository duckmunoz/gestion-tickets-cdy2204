package cl.duoc.ejemplo.ms.administracion.archivos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import cl.duoc.ejemplo.ms.administracion.archivos.entity.TicketProcesado;

public interface TicketProcesadoRepository
        extends JpaRepository<TicketProcesado, String> {

    List<TicketProcesado> findByUsuarioIgnoreCase(String usuario);

    List<TicketProcesado> findByEventoIgnoreCase(String evento);
}
