package com.richard.person.infrastructure.persistence.repositories;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import com.richard.person.infrastructure.persistence.entities.AddressEntity;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("PersonRepository Integration Tests")
class PersonRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private PersonRepository personRepository;

    private PersonEntity personEntity;
    private AddressEntity addressEntity;

    @BeforeEach
    void setUp() {
        addressEntity = AddressEntity.builder()
                .street("Rua das Flores, 123")
                .city("São Paulo")
                .state("SP")
                .country("Brasil")
                .zipCode("01234-567")
                .build();

        personEntity = PersonEntity.builder()
                .name("João Silva")
                .age(30)
                .address(addressEntity)
                .build();
    }

    @Test
    @DisplayName("Deve salvar pessoa com sucesso")
    void shouldSavePersonSuccessfully() {
        // When
        PersonEntity savedPerson = personRepository.save(personEntity);

        // Then
        assertThat(savedPerson).isNotNull();
        assertThat(savedPerson.getId()).isNotNull();
        assertThat(savedPerson.getName()).isEqualTo("João Silva");
        assertThat(savedPerson.getAge()).isEqualTo(30);
        assertThat(savedPerson.getAddress()).isNotNull();
        assertThat(savedPerson.getAddress().getStreet()).isEqualTo("Rua das Flores, 123");
        assertThat(savedPerson.getAddress().getCity()).isEqualTo("São Paulo");
        assertThat(savedPerson.getAddress().getState()).isEqualTo("SP");
        assertThat(savedPerson.getAddress().getCountry()).isEqualTo("Brasil");
        assertThat(savedPerson.getAddress().getZipCode()).isEqualTo("01234-567");

        // Verify that the person was persisted in the database
        PersonEntity foundPerson = entityManager.find(PersonEntity.class, savedPerson.getId());
        assertThat(foundPerson).isNotNull();
        assertThat(foundPerson.getName()).isEqualTo("João Silva");
    }

    @Test
    @DisplayName("Deve retornar lista vazia quando não há pessoas")
    void shouldReturnEmptyListWhenNoPersonsExist() {
        // When
        List<PersonEntity> persons = personRepository.findAll();

        // Then
        assertThat(persons).isNotNull();
        assertThat(persons).isEmpty();
    }

    @Test
    @DisplayName("Deve retornar todas as pessoas quando existem dados")
    void shouldReturnAllPersonsWhenDataExists() {
        // Given
        AddressEntity address2 = AddressEntity.builder()
                .street("Avenida Paulista, 456")
                .city("São Paulo")
                .state("SP")
                .country("Brasil")
                .zipCode("01310-100")
                .build();

        PersonEntity person2 = PersonEntity.builder()
                .name("Maria Santos")
                .age(25)
                .address(address2)
                .build();

        entityManager.persistAndFlush(personEntity);
        entityManager.persistAndFlush(person2);

        // When
        List<PersonEntity> persons = personRepository.findAll();

        // Then
        assertThat(persons).isNotNull();
        assertThat(persons).hasSize(2);
        assertThat(persons).extracting(PersonEntity::getName)
                .containsExactlyInAnyOrder("João Silva", "Maria Santos");
        assertThat(persons).extracting(PersonEntity::getAge)
                .containsExactlyInAnyOrder(30, 25);
    }

    @Test
    @DisplayName("Deve retornar pessoa quando encontrada por ID")
    void shouldReturnPersonWhenFoundById() {
        // Given
        PersonEntity savedPerson = entityManager.persistAndFlush(personEntity);
        UUID personId = savedPerson.getId();

        // When
        Optional<PersonEntity> foundPerson = personRepository.findById(personId);

        // Then
        assertThat(foundPerson).isPresent();
        assertThat(foundPerson.get().getId()).isEqualTo(personId);
        assertThat(foundPerson.get().getName()).isEqualTo("João Silva");
        assertThat(foundPerson.get().getAge()).isEqualTo(30);
        assertThat(foundPerson.get().getAddress()).isNotNull();
        assertThat(foundPerson.get().getAddress().getStreet()).isEqualTo("Rua das Flores, 123");
    }

    @Test
    @DisplayName("Deve retornar Optional vazio quando pessoa não for encontrada por ID")
    void shouldReturnEmptyOptionalWhenPersonNotFoundById() {
        // Given
        UUID nonExistentId = UUID.randomUUID();

        // When
        Optional<PersonEntity> foundPerson = personRepository.findById(nonExistentId);

        // Then
        assertThat(foundPerson).isEmpty();
    }

    @Test
    @DisplayName("Deve verificar integridade dos dados salvos")
    void shouldVerifyDataIntegrityAfterSave() {
        // Given
        PersonEntity originalPerson = PersonEntity.builder()
                .name("Carlos Oliveira")
                .age(35)
                .address(AddressEntity.builder()
                        .street("Rua da Consolação, 789")
                        .city("São Paulo")
                        .state("SP")
                        .country("Brasil")
                        .zipCode("01302-000")
                        .build())
                .build();

        // When
        PersonEntity savedPerson = personRepository.save(originalPerson);
        entityManager.flush();
        entityManager.clear(); // Clear the persistence context to force a fresh query

        PersonEntity retrievedPerson = personRepository.findById(savedPerson.getId()).orElse(null);

        // Then
        assertThat(retrievedPerson).isNotNull();
        assertThat(retrievedPerson.getId()).isEqualTo(savedPerson.getId());
        assertThat(retrievedPerson.getName()).isEqualTo("Carlos Oliveira");
        assertThat(retrievedPerson.getAge()).isEqualTo(35);
        
        // Verify address integrity
        assertThat(retrievedPerson.getAddress()).isNotNull();
        assertThat(retrievedPerson.getAddress().getStreet()).isEqualTo("Rua da Consolação, 789");
        assertThat(retrievedPerson.getAddress().getCity()).isEqualTo("São Paulo");
        assertThat(retrievedPerson.getAddress().getState()).isEqualTo("SP");
        assertThat(retrievedPerson.getAddress().getCountry()).isEqualTo("Brasil");
        assertThat(retrievedPerson.getAddress().getZipCode()).isEqualTo("01302-000");
        
        // Verify that all data matches exactly
        assertThat(retrievedPerson.getName()).isEqualTo(originalPerson.getName());
        assertThat(retrievedPerson.getAge()).isEqualTo(originalPerson.getAge());
        assertThat(retrievedPerson.getAddress().getStreet()).isEqualTo(originalPerson.getAddress().getStreet());
        assertThat(retrievedPerson.getAddress().getCity()).isEqualTo(originalPerson.getAddress().getCity());
        assertThat(retrievedPerson.getAddress().getState()).isEqualTo(originalPerson.getAddress().getState());
        assertThat(retrievedPerson.getAddress().getCountry()).isEqualTo(originalPerson.getAddress().getCountry());
        assertThat(retrievedPerson.getAddress().getZipCode()).isEqualTo(originalPerson.getAddress().getZipCode());
    }

    @Test
    @DisplayName("Deve verificar relacionamento embedded Address")
    void shouldVerifyEmbeddedAddressRelationship() {
        // Given
        PersonEntity personWithoutAddress = PersonEntity.builder()
                .name("Maria Santos")
                .age(28)
                .build();

        PersonEntity personWithAddress = PersonEntity.builder()
                .name("Pedro Costa")
                .age(40)
                .address(AddressEntity.builder()
                        .street("Avenida Paulista, 1000")
                        .city("São Paulo")
                        .state("SP")
                        .country("Brasil")
                        .zipCode("01310-100")
                        .build())
                .build();

        // When
        PersonEntity savedPersonWithoutAddress = personRepository.save(personWithoutAddress);
        PersonEntity savedPersonWithAddress = personRepository.save(personWithAddress);
        entityManager.flush();

        // Then - Person without address
        assertThat(savedPersonWithoutAddress.getId()).isNotNull();
        assertThat(savedPersonWithoutAddress.getName()).isEqualTo("Maria Santos");
        assertThat(savedPersonWithoutAddress.getAddress()).isNull();

        // Then - Person with address
        assertThat(savedPersonWithAddress.getId()).isNotNull();
        assertThat(savedPersonWithAddress.getName()).isEqualTo("Pedro Costa");
        assertThat(savedPersonWithAddress.getAddress()).isNotNull();
        assertThat(savedPersonWithAddress.getAddress().getStreet()).isEqualTo("Avenida Paulista, 1000");
        assertThat(savedPersonWithAddress.getAddress().getCity()).isEqualTo("São Paulo");
        assertThat(savedPersonWithAddress.getAddress().getState()).isEqualTo("SP");
        assertThat(savedPersonWithAddress.getAddress().getCountry()).isEqualTo("Brasil");
        assertThat(savedPersonWithAddress.getAddress().getZipCode()).isEqualTo("01310-100");

        // Verify that address is embedded (not a separate entity)
        // The address should be stored in the same table as the person
        PersonEntity retrievedPerson = entityManager.find(PersonEntity.class, savedPersonWithAddress.getId());
        assertThat(retrievedPerson.getAddress()).isNotNull();
        assertThat(retrievedPerson.getAddress()).isEqualTo(savedPersonWithAddress.getAddress());
    }

    @Test
    @DisplayName("Deve permitir atualizar endereço embedded")
    void shouldAllowUpdatingEmbeddedAddress() {
        // Given
        PersonEntity person = PersonEntity.builder()
                .name("Ana Silva")
                .age(32)
                .address(AddressEntity.builder()
                        .street("Rua Original, 100")
                        .city("Rio de Janeiro")
                        .state("RJ")
                        .country("Brasil")
                        .zipCode("20000-000")
                        .build())
                .build();

        PersonEntity savedPerson = personRepository.save(person);
        entityManager.flush();

        // When - Update address
        AddressEntity newAddress = AddressEntity.builder()
                .street("Rua Nova, 200")
                .city("Brasília")
                .state("DF")
                .country("Brasil")
                .zipCode("70000-000")
                .build();

        savedPerson.updateAddress(newAddress);
        PersonEntity updatedPerson = personRepository.save(savedPerson);
        entityManager.flush();

        // Then
        PersonEntity retrievedPerson = personRepository.findById(updatedPerson.getId()).orElse(null);
        assertThat(retrievedPerson).isNotNull();
        assertThat(retrievedPerson.getAddress()).isNotNull();
        assertThat(retrievedPerson.getAddress().getStreet()).isEqualTo("Rua Nova, 200");
        assertThat(retrievedPerson.getAddress().getCity()).isEqualTo("Brasília");
        assertThat(retrievedPerson.getAddress().getState()).isEqualTo("DF");
        assertThat(retrievedPerson.getAddress().getZipCode()).isEqualTo("70000-000");
    }

    @Test
    @DisplayName("Deve gerar UUID automaticamente ao salvar pessoa")
    void shouldGenerateUuidAutomaticallyWhenSavingPerson() {
        // Given
        PersonEntity personWithoutId = PersonEntity.builder()
                .name("Roberto Lima")
                .age(45)
                .address(AddressEntity.builder()
                        .street("Rua dos Testes, 456")
                        .city("Belo Horizonte")
                        .state("MG")
                        .country("Brasil")
                        .zipCode("30000-000")
                        .build())
                .build();

        // Verify that ID is null before saving
        assertThat(personWithoutId.getId()).isNull();

        // When
        PersonEntity savedPerson = personRepository.save(personWithoutId);

        // Then
        assertThat(savedPerson.getId()).isNotNull();
        assertThat(savedPerson.getId()).isInstanceOf(UUID.class);
        
        // Verify that the generated UUID is valid
        String uuidString = savedPerson.getId().toString();
        assertThat(uuidString).matches("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    }

    @Test
    @DisplayName("Deve gerar UUIDs únicos para diferentes pessoas")
    void shouldGenerateUniqueUuidsForDifferentPersons() {
        // Given
        PersonEntity person1 = PersonEntity.builder()
                .name("Pessoa Um")
                .age(25)
                .build();

        PersonEntity person2 = PersonEntity.builder()
                .name("Pessoa Dois")
                .age(30)
                .build();

        PersonEntity person3 = PersonEntity.builder()
                .name("Pessoa Três")
                .age(35)
                .build();

        // When
        PersonEntity savedPerson1 = personRepository.save(person1);
        PersonEntity savedPerson2 = personRepository.save(person2);
        PersonEntity savedPerson3 = personRepository.save(person3);

        // Then
        assertThat(savedPerson1.getId()).isNotNull();
        assertThat(savedPerson2.getId()).isNotNull();
        assertThat(savedPerson3.getId()).isNotNull();

        // Verify all UUIDs are different
        assertThat(savedPerson1.getId()).isNotEqualTo(savedPerson2.getId());
        assertThat(savedPerson1.getId()).isNotEqualTo(savedPerson3.getId());
        assertThat(savedPerson2.getId()).isNotEqualTo(savedPerson3.getId());

        // Verify all are valid UUIDs
        assertThat(savedPerson1.getId()).isInstanceOf(UUID.class);
        assertThat(savedPerson2.getId()).isInstanceOf(UUID.class);
        assertThat(savedPerson3.getId()).isInstanceOf(UUID.class);
    }

    @Test
    @DisplayName("Deve preservar UUID existente ao atualizar pessoa")
    void shouldPreserveExistingUuidWhenUpdatingPerson() {
        // Given
        PersonEntity person = PersonEntity.builder()
                .name("Pessoa Original")
                .age(40)
                .build();

        PersonEntity savedPerson = personRepository.save(person);
        UUID originalId = savedPerson.getId();

        // When - Update person data
        savedPerson.setName("Pessoa Atualizada");
        savedPerson.setAge(41);
        PersonEntity updatedPerson = personRepository.save(savedPerson);

        // Then
        assertThat(updatedPerson.getId()).isEqualTo(originalId);
        assertThat(updatedPerson.getName()).isEqualTo("Pessoa Atualizada");
        assertThat(updatedPerson.getAge()).isEqualTo(41);

        // Verify in database
        PersonEntity retrievedPerson = personRepository.findById(originalId).orElse(null);
        assertThat(retrievedPerson).isNotNull();
        assertThat(retrievedPerson.getId()).isEqualTo(originalId);
        assertThat(retrievedPerson.getName()).isEqualTo("Pessoa Atualizada");
        assertThat(retrievedPerson.getAge()).isEqualTo(41);
    }
}