
package cl.duoc.ejemplo.ms.administracion.archivos.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;

import cl.duoc.ejemplo.ms.administracion.archivos.dto.TicketMessage;
import cl.duoc.ejemplo.ms.administracion.archivos.entity.TicketProcesado;
import cl.duoc.ejemplo.ms.administracion.archivos.repository.TicketProcesadoRepository;

import org.springframework.stereotype.Service;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;

@Service
public class TicketConsumer {

    private final ObjectMapper objectMapper;
    private final TicketProcesadoRepository repository;

    public TicketConsumer(
            ObjectMapper objectMapper,
            TicketProcesadoRepository repository) {

        this.objectMapper = objectMapper;
        this.repository = repository;
    }

        @RabbitListener(queues = "${tickets.rabbitmq.queue}")
    public void recibirMensaje(String mensaje) {
        try {
            procesar(mensaje);
            System.out.println("Ticket procesado correctamente en Oracle");
        } catch (Exception e) {
            throw new AmqpRejectAndDontRequeueException(
                "Mensaje rechazado y enviado a DLQ", e);
        }
    }

    public void procesar(String mensaje) throws Exception {

        TicketMessage ticket = objectMapper.readValue(
                mensaje, TicketMessage.class);

        if (ticket.nombreArchivo() == null
                || ticket.nombreArchivo().isBlank()
                || ticket.evento() == null
                || ticket.evento().isBlank()
                || ticket.usuario() == null
                || ticket.usuario().isBlank()
                || ticket.cantidad() <= 0
                || ticket.fecha() == null
                || !"CONFIRMADO".equals(ticket.estado())) {

            throw new IllegalArgumentException(
                    "Mensaje de ticket no valido");
        }

        TicketProcesado registro = TicketProcesado.builder()
                .nombreArchivo(ticket.nombreArchivo())
                .evento(ticket.evento())
                .usuario(ticket.usuario())
                .cantidad(ticket.cantidad())
                .fecha(ticket.fecha())
                .estado(ticket.estado())
                .build();

        repository.saveAndFlush(registro);
    }
}
