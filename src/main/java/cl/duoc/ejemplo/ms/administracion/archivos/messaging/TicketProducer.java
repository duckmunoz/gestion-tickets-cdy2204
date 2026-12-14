
package cl.duoc.ejemplo.ms.administracion.archivos.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import cl.duoc.ejemplo.ms.administracion.archivos.dto.TicketMessage;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TicketProducer {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String queue;

    public TicketProducer(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            @Value("${tickets.rabbitmq.queue}") String queue) {

        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.queue = queue;
    }

    public void enviar(TicketMessage ticket) {
        try {
            String mensaje = objectMapper.writeValueAsString(ticket);
            rabbitTemplate.convertAndSend("", queue, mensaje);
        } catch (Exception e) {
            throw new IllegalStateException(
                    "Error al publicar ticket en RabbitMQ", e);
        }
    }
}
