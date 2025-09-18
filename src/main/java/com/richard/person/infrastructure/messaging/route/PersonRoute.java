package com.richard.person.infrastructure.messaging.route;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.richard.person.infrastructure.messaging.dto.PersonMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.builder.RouteBuilder;
import org.apache.camel.component.jackson.JacksonDataFormat;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PersonRoute extends RouteBuilder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void configure() throws Exception {

        JacksonDataFormat format = new JacksonDataFormat();

        from("direct:sendPersonCreated")
                .log("PersonRoute - Recebendo mensagem para envio: ${body}")
                .marshal(format)
                .log("PersonRoute - Mensagem serializada: ${body}")
                .to("spring-rabbitmq:person-created")
                .log("PersonRoute - Mensagem enviada para RabbitMQ com sucesso");


        from("spring-rabbitmq:person-created")
                .log("PersonRoute - Mensagem recebida do RabbitMQ: ${body}")
                .process(exchange -> {
                    try {
                        String messageBody = exchange.getIn().getBody(String.class);
                        log.info("PersonRoute - Mensagem como String: {}", messageBody);
                        
                        if (messageBody != null && !messageBody.trim().isEmpty()) {
                            PersonMessage message = objectMapper.readValue(messageBody, PersonMessage.class);
                            log.info("PersonRoute - Processando pessoa consumida: {} com ID: {}", message.getName(), message.getId());
                        } else {
                            log.warn("PersonRoute - Mensagem recebida é null ou vazia, não foi possível processar");
                        }
                    } catch (Exception e) {
                        log.error("PersonRoute - Erro ao processar mensagem: {}", e.getMessage(), e);
                    }
                });
    }

}
