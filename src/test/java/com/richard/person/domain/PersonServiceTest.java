package com.richard.person.domain;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.camel.ProducerTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.richard.person.application.utils.ZipCodeValidator;
import com.richard.person.infrastructure.messaging.dto.PersonMessage;
import com.richard.person.infrastructure.messaging.mapper.PersonMessageMapper;
import com.richard.person.infrastructure.persistence.entities.AddressEntity;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import com.richard.person.infrastructure.persistence.repositories.PersonRepository;

@ExtendWith(MockitoExtension.class)
@DisplayName("PersonService Unit Tests")
class PersonServiceTest {

    @Mock
    private PersonRepository repository;

    @Mock
    private PersonMessageMapper messageMapper;

    @Mock
    private ProducerTemplate producerTemplate;

    @InjectMocks
    private PersonService personService;

    private PersonEntity personEntity;
    private AddressEntity addressEntity;
    private PersonMessage personMessage;
    private UUID personId;

    @BeforeEach
    void setUp() {
        personId = UUID.randomUUID();
        
        addressEntity = AddressEntity.builder()
                .street("Rua das Flores, 123")
                .city("São Paulo")
                .state("SP")
                .country("Brasil")
                .zipCode("12345-678")
                .build();

        personEntity = PersonEntity.builder()
                .id(personId)
                .name("João Silva")
                .age(30)
                .address(addressEntity)
                .build();

        personMessage = new PersonMessage();
        personMessage.setId(personId);
        personMessage.setName("João Silva");
        personMessage.setAge(30);
    }

    @Test
    @DisplayName("Deve criar pessoa com sucesso")
    void shouldCreatePersonSuccessfully() {
        // Given
        PersonEntity savedEntity = PersonEntity.builder()
                .id(personId)
                .name("João Silva")
                .age(30)
                .address(addressEntity)
                .build();

        when(repository.save(personEntity)).thenReturn(savedEntity);
        when(messageMapper.toMessage(savedEntity)).thenReturn(personMessage);

        try (MockedStatic<ZipCodeValidator> mockedValidator = mockStatic(ZipCodeValidator.class)) {
            mockedValidator.when(() -> ZipCodeValidator.validate("12345-678"))
                    .thenAnswer(invocation -> null);

            // When
            assertThatCode(() -> personService.create(personEntity))
                    .doesNotThrowAnyException();

            // Then
            verify(repository).save(personEntity);
            verify(messageMapper).toMessage(savedEntity);
            verify(producerTemplate).sendBody(PersonService.DIRECT_SEND_PERSON_CREATED, personMessage);
            mockedValidator.verify(() -> ZipCodeValidator.validate("12345-678"));
        }
    }

    @Test
    @DisplayName("Deve lançar exceção quando pessoa for nula")
    void shouldThrowExceptionWhenPersonIsNull() {
        // When & Then
        assertThatThrownBy(() -> personService.create(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Person cannot be null");

        // Verify that no interactions occurred with dependencies
        verifyNoInteractions(repository);
        verifyNoInteractions(messageMapper);
        verifyNoInteractions(producerTemplate);
    }

    @Test
    @DisplayName("Deve lançar exceção quando CEP for inválido")
    void shouldThrowExceptionWhenZipCodeIsInvalid() {
        // Given
        try (MockedStatic<ZipCodeValidator> mockedValidator = mockStatic(ZipCodeValidator.class)) {
            mockedValidator.when(() -> ZipCodeValidator.validate("12345-678"))
                    .thenThrow(new IllegalArgumentException("Invalid ZIP code format. Expected: 12345-678"));

            // When & Then
            assertThatThrownBy(() -> personService.create(personEntity))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid ZIP code format. Expected: 12345-678");

            // Verify that validation was called but save was not
            mockedValidator.verify(() -> ZipCodeValidator.validate("12345-678"));
            verifyNoInteractions(repository);
            verifyNoInteractions(messageMapper);
            verifyNoInteractions(producerTemplate);
        }
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando não existem pessoas")
    void shouldReturnEmptyListWhenNoPersonsExist() {
        // Given
        when(repository.findAll()).thenReturn(Collections.emptyList());

        // When
        List<PersonEntity> result = personService.findAll();

        // Then
        assertThat(result).isNotNull();
        assertThat(result).isEmpty();
        
        verify(repository).findAll();
    }

    @Test
    @DisplayName("Deve retornar lista de pessoas quando existem dados")
    void shouldReturnPersonsListWhenDataExists() {
        // Given
        PersonEntity person1 = PersonEntity.builder()
                .id(UUID.randomUUID())
                .name("João Silva")
                .age(30)
                .address(addressEntity)
                .build();

        PersonEntity person2 = PersonEntity.builder()
                .id(UUID.randomUUID())
                .name("Maria Santos")
                .age(25)
                .address(addressEntity)
                .build();

        List<PersonEntity> persons = Arrays.asList(person1, person2);
        when(repository.findAll()).thenReturn(persons);

        // When
        List<PersonEntity> result = personService.findAll();

        // Then
        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result).containsExactly(person1, person2);
        
        verify(repository).findAll();
    }

    @Test
    @DisplayName("Deve lançar exceção quando ID for nulo")
    void shouldThrowExceptionWhenIdIsNull() {
        // When & Then
        assertThatThrownBy(() -> personService.findById(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("ID cannot be null");

        // Verify that no interactions occurred with repository
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("Deve retornar pessoa quando encontrada por ID")
    void shouldReturnPersonWhenFoundById() {
        // Given
        when(repository.findById(personId)).thenReturn(Optional.of(personEntity));

        // When
        Optional<PersonEntity> result = personService.findById(personId);

        // Then
        assertThat(result).isPresent();
        assertThat(result.get()).isEqualTo(personEntity);
        
        verify(repository).findById(personId);
    }

    @Test
    @DisplayName("Deve retornar Optional vazio quando pessoa não for encontrada")
    void shouldReturnEmptyOptionalWhenPersonNotFound() {
        // Given
        when(repository.findById(personId)).thenReturn(Optional.empty());

        // When
        Optional<PersonEntity> result = personService.findById(personId);

        // Then
        assertThat(result).isEmpty();
        
        verify(repository).findById(personId);
    }
}