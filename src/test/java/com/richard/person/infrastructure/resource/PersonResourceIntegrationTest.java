package com.richard.person.infrastructure.resource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.richard.person.domain.PersonService;
import com.richard.person.infrastructure.persistence.entities.AddressEntity;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import com.richard.person.infrastructure.resource.mapper.PersonMapper;
import com.richard.person.infrastructure.resource.request.AddressRequest;
import com.richard.person.infrastructure.resource.request.PersonRequest;
import com.richard.person.infrastructure.resource.response.AddressResponse;
import com.richard.person.infrastructure.resource.response.PersonResponse;

@WebMvcTest(PersonResource.class)
@DisplayName("Person Resource Integration Test - Contract & API Validation")
class PersonResourceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PersonService personService;

    @MockBean
    private PersonMapper personMapper;

    private PersonRequest personRequest;
    private PersonEntity personEntity;
    private PersonResponse personResponse;
    private UUID personId;

    @BeforeEach
    void setUp() {
        personId = UUID.randomUUID();
        personRequest = createPersonRequest();
        
        // Setup PersonEntity mock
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

        // Setup PersonResponse mock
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

        // Configure mocks
        doNothing().when(personService).create(any(PersonEntity.class));
        when(personService.findAll()).thenReturn(List.of(personEntity));
        when(personMapper.toEntity(any(PersonRequest.class))).thenReturn(personEntity);
        when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);
    }

    @Test
    @DisplayName("Should create person successfully")
    void shouldCreatePersonSuccessfully() throws Exception {
        mockMvc.perform(post("/persons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(personRequest)))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Should return persons list")
    void shouldReturnPersonsList() throws Exception {
        mockMvc.perform(get("/persons")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].name").value("João Silva"))
                .andExpect(jsonPath("$[0].age").value(30));
    }

    private PersonRequest createPersonRequest() {
        AddressRequest addressRequest = new AddressRequest();
        addressRequest.setStreet("123 Main St");
        addressRequest.setCity("New York");
        addressRequest.setState("NY");
        addressRequest.setZipCode("10001");

        PersonRequest request = new PersonRequest();
        request.setName("John Doe");
        request.setAge(30);
        request.setAddress(addressRequest);

        return request;
    }
}