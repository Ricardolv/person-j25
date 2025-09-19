package com.richard.person.infrastructure.resource;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.richard.person.domain.PersonService;
import com.richard.person.infrastructure.persistence.entities.AddressEntity;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import com.richard.person.infrastructure.resource.mapper.PersonMapper;
import com.richard.person.infrastructure.resource.request.AddressRequest;
import com.richard.person.infrastructure.resource.request.PersonRequest;
import com.richard.person.infrastructure.resource.response.AddressResponse;
import com.richard.person.infrastructure.resource.response.PersonResponse;

@ExtendWith(MockitoExtension.class)
@DisplayName("PersonResource Unit Tests")
class PersonResourceTest {

    @Mock
    private PersonService personService;

    @Mock
    private PersonMapper personMapper;

    @InjectMocks
    private PersonResource personResource;

    private PersonRequest personRequest;
    private PersonEntity personEntity;
    private PersonResponse personResponse;
    private UUID personId;

    @BeforeEach
    void setUp() {
        personId = UUID.randomUUID();
        
        // Setup PersonRequest
        AddressRequest addressRequest = new AddressRequest();
        addressRequest.setStreet("Rua das Flores, 123");
        addressRequest.setCity("São Paulo");
        addressRequest.setState("SP");
        addressRequest.setCountry("Brasil");
        addressRequest.setZipCode("01234-567");

        personRequest = new PersonRequest();
        personRequest.setName("João Silva");
        personRequest.setAge(30);
        personRequest.setAddress(addressRequest);

        // Setup PersonEntity
        AddressEntity addressEntity = AddressEntity.builder()
                .street("Rua das Flores, 123")
                .city("São Paulo")
                .state("SP")
                .country("Brasil")
                .zipCode("01234-567")
                .build();

        personEntity = PersonEntity.builder()
                .id(personId)
                .name("João Silva")
                .age(30)
                .address(addressEntity)
                .build();

        // Setup PersonResponse
        AddressResponse addressResponse = new AddressResponse(
                "Rua das Flores, 123",
                "São Paulo",
                "SP",
                "Brasil",
                "01234-567"
        );

        personResponse = new PersonResponse(
                personId,
                "João Silva",
                30,
                addressResponse
        );
    }

    @Test
    @DisplayName("Deve criar pessoa com sucesso")
    void shouldCreatePersonSuccessfully() {
        // Given
        when(personMapper.toEntity(personRequest)).thenReturn(personEntity);
        doNothing().when(personService).create(personEntity);

        // When
        ResponseEntity<Void> response = personResource.create(personRequest);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        
        verify(personMapper).toEntity(personRequest);
        verify(personService).create(personEntity);
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando não há pessoas")
    void shouldReturnEmptyListWhenNoPersonsExist() {
        // Given
        when(personService.findAll()).thenReturn(Collections.emptyList());

        // When
        ResponseEntity<List<PersonResponse>> response = personResource.persons();

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).isEmpty();
        
        verify(personService).findAll();
    }

    @Test
    @DisplayName("Deve retornar lista de pessoas quando existem dados")
    void shouldReturnPersonsListWhenDataExists() {
        // Given
        List<PersonEntity> entities = Arrays.asList(personEntity);
        when(personService.findAll()).thenReturn(entities);
        when(personMapper.toResponse(personEntity)).thenReturn(personResponse);

        // When
        ResponseEntity<List<PersonResponse>> response = personResource.persons();

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0)).isEqualTo(personResponse);
        
        verify(personService).findAll();
        verify(personMapper).toResponse(personEntity);
    }

    @Test
    @DisplayName("Deve retornar pessoa quando encontrada por ID")
    void shouldReturnPersonWhenFoundById() {
        // Given
        when(personService.findById(personId)).thenReturn(Optional.of(personEntity));
        when(personMapper.toResponse(personEntity)).thenReturn(personResponse);

        // When
        ResponseEntity<PersonResponse> response = personResource.findById(personId);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).isEqualTo(personResponse);
        
        verify(personService).findById(personId);
        verify(personMapper).toResponse(personEntity);
    }

    @Test
    @DisplayName("Deve retornar 404 quando pessoa não for encontrada por ID")
    void shouldReturnNotFoundWhenPersonNotFoundById() {
        // Given
        when(personService.findById(personId)).thenReturn(Optional.empty());

        // When
        ResponseEntity<PersonResponse> response = personResource.findById(personId);

        // Then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNull();
        
        verify(personService).findById(personId);
    }
}