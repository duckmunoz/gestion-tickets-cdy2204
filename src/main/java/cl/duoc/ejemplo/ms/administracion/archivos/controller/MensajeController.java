
package cl.duoc.ejemplo.ms.administracion.archivos.controller;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import cl.duoc.ejemplo.ms.administracion.archivos.messaging.TicketConsumer;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mensajes")
public class MensajeController {

    private final RabbitTemplate rabbitTemplate;
    private final TicketConsumer consumer;
    private final String queue;

    public MensajeController(
            RabbitTemplate rabbitTemplate,
            TicketConsumer consumer,
            @Value("${tickets.rabbitmq.queue}") String queue) {

        this.rabbitTemplate = rabbitTemplate;
        this.consumer = consumer;
        this.queue = queue;
    }

    @PostMapping("/procesar")
    public Map<String, Object> procesarMensaje() {

        return rabbitTemplate.execute(channel -> {

            var mensaje = channel.basicGet(queue, false);

            if (mensaje == null) {
                return Map.of(
                        "estado", "SIN_MENSAJES",
                        "mensaje", "La cola esta vacia");
            }

            long deliveryTag = mensaje.getEnvelope().getDeliveryTag();

            try {
                String contenido = new String(
                        mensaje.getBody(),
                        StandardCharsets.UTF_8);

                consumer.procesar(contenido);

            } catch (Exception e) {

                channel.basicReject(deliveryTag, false);

                return Map.of(
                        "estado", "ERROR",
                        "mensaje", "Mensaje enviado a cola de errores");
            }

            channel.basicAck(deliveryTag, false);

            return Map.of(
                    "estado", "PROCESADO",
                    "mensaje", "Ticket almacenado en Oracle");
        });
    }
}
