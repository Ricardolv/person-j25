package com.richard.person.infrastructure.resource;

import com.richard.person.domain.PersonService;
import com.richard.person.infrastructure.persistence.entities.AddressEntity;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("test")
public class PersonResourceContractTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockBean
    private PersonService personService;

    @BeforeEach
    public void setup() {
        RestAssuredMockMvc.webAppContextSetup(webApplicationContext);
        
        // Mock para criação de pessoa
        doNothing().when(personService).create(any(PersonEntity.class));
        
        // Mock para listagem de pessoas
        PersonEntity mockPerson = PersonEntity.builder()
                .id(UUID.fromString("550e8400-e29b-41d4-a716-446655440000"))
                .name("João Silva")
                .age(30)
                .address(AddressEntity.builder()
                        .street("Rua das Flores, 123")
                        .city("São Paulo")
                        .state("SP")
                        .country("Brasil")
                        .zipCode("01234-567")
                        .build())
                .build();
        
        when(personService.findAll()).thenReturn(List.of(mockPerson));
        when(personService.findById(any(UUID.class))).thenReturn(Optional.of(mockPerson));
    }
}