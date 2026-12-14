package cl.duoc.ejemplo.ms.administracion.archivos.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public Queue ticketsQueue(
            @Value("${tickets.rabbitmq.queue}") String queue) {

        return QueueBuilder.durable(queue)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key",
                        errorQueueName)
                .build();
    }

    @Value("${tickets.rabbitmq.error-queue}")
    private String errorQueueName;

    @Bean
    public Queue ticketsErrorQueue() {
        return QueueBuilder.durable(errorQueueName).build();
    }
}
