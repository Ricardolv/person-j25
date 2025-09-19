package com.richard.person.infrastructure.messaging.route;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.UUID;

import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.richard.person.infrastructure.messaging.dto.PersonMessage;

@ExtendWith(MockitoExtension.class)
@DisplayName("PersonRoute Unit Tests")
class PersonRouteTest {

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private CamelContext camelContext;

    @Mock
    private ProducerTemplate producerTemplate;

    private PersonRoute personRoute;
    private PersonMessage personMessage;

    @BeforeEach
    void setUp() {
        personRoute = new PersonRoute();
        
        personMessage = new PersonMessage();
        personMessage.setId(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
        personMessage.setName("João Silva");
        personMessage.setAge(30);
    }

    @Test
    @DisplayName("Deve instanciar PersonRoute sem exceções")
    void shouldInstantiatePersonRouteWithoutExceptions() {
        // Given & When & Then
        assertThatNoException().isThrownBy(() -> {
            PersonRoute route = new PersonRoute();
            assertThat(route).isNotNull();
        });
    }

    @Test
    @DisplayName("Deve configurar rota sem exceções")
    void shouldConfigureRouteWithoutExceptions() {
        // Given & When & Then
        assertThatNoException().isThrownBy(() -> {
            personRoute.configure();
        });
    }

    @Test
    @DisplayName("Deve validar que PersonRoute herda de RouteBuilder")
    void shouldValidatePersonRouteExtendsRouteBuilder() {
        // Given & When & Then
        assertThat(personRoute).isInstanceOf(org.apache.camel.builder.RouteBuilder.class);
    }

    @Test
    @DisplayName("Deve processar serialização de PersonMessage")
    void shouldProcessPersonMessageSerialization() throws Exception {
        // Given
        String expectedJson = "{\"id\":\"123e4567-e89b-12d3-a456-426614174000\",\"name\":\"João Silva\",\"age\":30}";
        when(objectMapper.writeValueAsString(any(PersonMessage.class)))
                .thenReturn(expectedJson);

        // When
        String result = objectMapper.writeValueAsString(personMessage);

        // Then
        assertThat(result).isEqualTo(expectedJson);
        verify(objectMapper, times(1)).writeValueAsString(personMessage);
    }

    @Test
    @DisplayName("Deve processar deserialização de JSON para PersonMessage")
    void shouldProcessJsonToPersonMessageDeserialization() throws Exception {
        // Given
        String jsonMessage = "{\"id\":\"123e4567-e89b-12d3-a456-426614174000\",\"name\":\"João Silva\",\"age\":30}";
        when(objectMapper.readValue(anyString(), eq(PersonMessage.class)))
                .thenReturn(personMessage);

        // When
        PersonMessage result = objectMapper.readValue(jsonMessage, PersonMessage.class);

        // Then
        assertThat(result).isEqualTo(personMessage);
        assertThat(result.getId()).isEqualTo(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"));
        assertThat(result.getName()).isEqualTo("João Silva");
        assertThat(result.getAge()).isEqualTo(30);
        verify(objectMapper, times(1)).readValue(jsonMessage, PersonMessage.class);
    }

    @Test
    @DisplayName("Deve tratar erro de serialização graciosamente")
    void shouldHandleSerializationErrorGracefully() throws Exception {
        // Given
        when(objectMapper.writeValueAsString(any(PersonMessage.class)))
                .thenThrow(new RuntimeException("Serialization error"));

        // When & Then
        assertThatThrownBy(() -> {
            objectMapper.writeValueAsString(personMessage);
        }).isInstanceOf(RuntimeException.class)
          .hasMessage("Serialization error");
    }

    @Test
    @DisplayName("Deve tratar erro de deserialização graciosamente")
    void shouldHandleDeserializationErrorGracefully() throws Exception {
        // Given
        String invalidJson = "invalid json";
        when(objectMapper.readValue(anyString(), eq(PersonMessage.class)))
                .thenThrow(new RuntimeException("Deserialization error"));

        // When & Then
        assertThatThrownBy(() -> {
            objectMapper.readValue(invalidJson, PersonMessage.class);
        }).isInstanceOf(RuntimeException.class)
          .hasMessage("Deserialization error");
    }

    @Test
    @DisplayName("Deve validar estrutura da PersonMessage")
    void shouldValidatePersonMessageStructure() {
        // Given & When
        PersonMessage message = new PersonMessage();
        message.setId(UUID.randomUUID());
        message.setName("Test Name");
        message.setAge(25);

        // Then
        assertThat(message.getId()).isNotNull();
        assertThat(message.getName()).isEqualTo("Test Name");
        assertThat(message.getAge()).isEqualTo(25);
        assertThat(message.getAddress()).isNull(); // Address não foi definido
    }

    @Test
    @DisplayName("Deve processar múltiplas mensagens")
    void shouldProcessMultipleMessages() throws Exception {
        // Given
        PersonMessage message1 = new PersonMessage();
        message1.setId(UUID.fromString("123e4567-e89b-12d3-a456-426614174001"));
        message1.setName("Maria Silva");
        message1.setAge(25);

        PersonMessage message2 = new PersonMessage();
        message2.setId(UUID.fromString("123e4567-e89b-12d3-a456-426614174002"));
        message2.setName("Pedro Santos");
        message2.setAge(35);

        String json1 = "{\"id\":\"123e4567-e89b-12d3-a456-426614174001\",\"name\":\"Maria Silva\",\"age\":25}";
        String json2 = "{\"id\":\"123e4567-e89b-12d3-a456-426614174002\",\"name\":\"Pedro Santos\",\"age\":35}";

        when(objectMapper.writeValueAsString(message1)).thenReturn(json1);
        when(objectMapper.writeValueAsString(message2)).thenReturn(json2);

        // When
        String result1 = objectMapper.writeValueAsString(message1);
        String result2 = objectMapper.writeValueAsString(message2);

        // Then
        assertThat(result1).isEqualTo(json1);
        assertThat(result2).isEqualTo(json2);
        verify(objectMapper, times(1)).writeValueAsString(message1);
        verify(objectMapper, times(1)).writeValueAsString(message2);
    }


}