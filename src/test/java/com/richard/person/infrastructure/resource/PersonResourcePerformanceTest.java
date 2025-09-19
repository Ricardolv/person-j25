package com.richard.person.infrastructure.resource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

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
@DisplayName("Person Resource Performance Tests - Load & Scalability")
class PersonResourcePerformanceTest {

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

    @BeforeEach
    void setUp() {
        personRequest = createPersonRequest();
        personEntity = createPersonEntity();
        personResponse = createPersonResponse();
    }

    @Nested
    @DisplayName("Load Testing")
    class LoadTests {

        @Test
        @DisplayName("Should handle high volume of person creation requests")
        void shouldHandleHighVolumePersonCreation() throws Exception {
            // Given
            when(personMapper.toEntity(any(PersonRequest.class))).thenReturn(personEntity);
            doNothing().when(personService).create(any(PersonEntity.class));

            int numberOfRequests = 100;
            long startTime = System.currentTimeMillis();

            // When - Executando múltiplas requisições sequenciais
            for (int i = 0; i < numberOfRequests; i++) {
                mockMvc.perform(post("/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(personRequest)))
                        .andExpect(status().isNoContent());
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            // Then - Validando performance
            assert duration < 10000 : "Should complete 100 requests within 10 seconds, took: " + duration + "ms";
            verify(personService, times(numberOfRequests)).create(any(PersonEntity.class));
        }

        @Test
        @DisplayName("Should handle concurrent person retrieval requests")
        void shouldHandleConcurrentPersonRetrieval() throws Exception {
            // Given
            when(personService.findAll()).thenReturn(List.of(personEntity));
            when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);

            int numberOfThreads = 10;
            int requestsPerThread = 10;
            ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);

            long startTime = System.currentTimeMillis();

            // When - Executando requisições concorrentes
            CompletableFuture<Void>[] futures = IntStream.range(0, numberOfThreads)
                    .mapToObj(threadIndex -> CompletableFuture.runAsync(() -> {
                        try {
                            for (int i = 0; i < requestsPerThread; i++) {
                                mockMvc.perform(get("/persons")
                                        .contentType(MediaType.APPLICATION_JSON))
                                        .andExpect(status().isOk());
                            }
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }, executor))
                    .toArray(CompletableFuture[]::new);

            CompletableFuture.allOf(futures).join();
            executor.shutdown();
            executor.awaitTermination(30, TimeUnit.SECONDS);

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            // Then - Validando performance concorrente
            assert duration < 15000 : "Should complete concurrent requests within 15 seconds, took: " + duration + "ms";
            verify(personService, times(numberOfThreads * requestsPerThread)).findAll();
        }

        @Test
        @DisplayName("Should maintain response time under load")
        void shouldMaintainResponseTimeUnderLoad() throws Exception {
            // Given
            when(personService.findAll()).thenReturn(List.of(personEntity));
            when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);

            int warmupRequests = 10;
            int testRequests = 50;

            // Warmup
            for (int i = 0; i < warmupRequests; i++) {
                mockMvc.perform(get("/persons"));
            }

            // When - Medindo tempo de resposta sob carga
            long totalTime = 0;
            for (int i = 0; i < testRequests; i++) {
                long requestStart = System.currentTimeMillis();
                
                mockMvc.perform(get("/persons")
                        .contentType(MediaType.APPLICATION_JSON))
                        .andExpect(status().isOk());
                
                long requestEnd = System.currentTimeMillis();
                totalTime += (requestEnd - requestStart);
            }

            double averageResponseTime = (double) totalTime / testRequests;

            // Then - Validando tempo médio de resposta
            assert averageResponseTime < 100 : "Average response time should be under 100ms, was: " + averageResponseTime + "ms";
        }
    }

    @Nested
    @DisplayName("Scalability Testing")
    class ScalabilityTests {

        @Test
        @DisplayName("Should scale linearly with increasing load")
        void shouldScaleLinearlyWithIncreasingLoad() throws Exception {
            // Given
            when(personService.findAll()).thenReturn(List.of(personEntity));
            when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);

            int[] loadLevels = {10, 20, 50};
            double[] responseTimes = new double[loadLevels.length];

            // When - Testando diferentes níveis de carga
            for (int i = 0; i < loadLevels.length; i++) {
                int requests = loadLevels[i];
                long startTime = System.currentTimeMillis();

                for (int j = 0; j < requests; j++) {
                    mockMvc.perform(get("/persons")
                            .contentType(MediaType.APPLICATION_JSON))
                            .andExpect(status().isOk());
                }

                long endTime = System.currentTimeMillis();
                responseTimes[i] = (double) (endTime - startTime) / requests;
            }

            // Then - Validando escalabilidade linear
            // O tempo por requisição não deve aumentar drasticamente
            double scalabilityRatio = responseTimes[2] / responseTimes[0]; // 50 req vs 10 req
            assert scalabilityRatio < 3.0 : "Scalability ratio should be less than 3x, was: " + scalabilityRatio;
        }

        @Test
        @DisplayName("Should handle memory efficiently under load")
        void shouldHandleMemoryEfficientlyUnderLoad() throws Exception {
            // Given
            when(personMapper.toEntity(any(PersonRequest.class))).thenReturn(personEntity);
            doNothing().when(personService).create(any(PersonEntity.class));

            Runtime runtime = Runtime.getRuntime();
            runtime.gc(); // Force garbage collection
            long initialMemory = runtime.totalMemory() - runtime.freeMemory();

            // When - Executando carga de trabalho intensiva
            int numberOfRequests = 200;
            for (int i = 0; i < numberOfRequests; i++) {
                mockMvc.perform(post("/persons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(personRequest)))
                        .andExpect(status().isNoContent());
            }

            runtime.gc(); // Force garbage collection
            long finalMemory = runtime.totalMemory() - runtime.freeMemory();
            long memoryIncrease = finalMemory - initialMemory;

            // Then - Validando uso eficiente de memória
            // Aumento de memória deve ser razoável (menos de 50MB)
            long maxMemoryIncrease = 50 * 1024 * 1024; // 50MB
            assert memoryIncrease < maxMemoryIncrease : 
                "Memory increase should be less than 50MB, was: " + (memoryIncrease / 1024 / 1024) + "MB";
        }

        @Test
        @DisplayName("Should handle burst traffic patterns")
        void shouldHandleBurstTrafficPatterns() throws Exception {
            // Given
            when(personService.findAll()).thenReturn(List.of(personEntity));
            when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);

            // When - Simulando tráfego em rajadas
            long burstStart = System.currentTimeMillis();
            
            // Primeira rajada - 30 requisições rápidas
            for (int i = 0; i < 30; i++) {
                mockMvc.perform(get("/persons"))
                        .andExpect(status().isOk());
            }
            
            // Pausa
            Thread.sleep(100);
            
            // Segunda rajada - 30 requisições rápidas
            for (int i = 0; i < 30; i++) {
                mockMvc.perform(get("/persons"))
                        .andExpect(status().isOk());
            }
            
            long burstEnd = System.currentTimeMillis();
            long burstDuration = burstEnd - burstStart;

            // Then - Validando capacidade de lidar com rajadas
            assert burstDuration < 5000 : "Should handle burst traffic within 5 seconds, took: " + burstDuration + "ms";
            verify(personService, times(60)).findAll();
        }
    }

    @Nested
    @DisplayName("Resource Utilization Tests")
    class ResourceUtilizationTests {

        @Test
        @DisplayName("Should optimize thread pool usage")
        void shouldOptimizeThreadPoolUsage() throws Exception {
            // Given
            when(personService.findAll()).thenReturn(List.of(personEntity));
            when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);

            int numberOfThreads = 5;
            int requestsPerThread = 20;
            ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads);

            // When - Executando com pool de threads limitado
            long startTime = System.currentTimeMillis();
            
            CompletableFuture<Void>[] futures = IntStream.range(0, numberOfThreads)
                    .mapToObj(threadIndex -> CompletableFuture.runAsync(() -> {
                        try {
                            for (int i = 0; i < requestsPerThread; i++) {
                                mockMvc.perform(get("/persons"))
                                        .andExpect(status().isOk());
                            }
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }, executor))
                    .toArray(CompletableFuture[]::new);

            CompletableFuture.allOf(futures).join();
            executor.shutdown();
            executor.awaitTermination(30, TimeUnit.SECONDS);

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            // Then - Validando eficiência do pool de threads
            assert duration < 10000 : "Should complete with limited thread pool within 10 seconds, took: " + duration + "ms";
            verify(personService, times(numberOfThreads * requestsPerThread)).findAll();
        }

        @Test
        @DisplayName("Should handle graceful degradation under extreme load")
        void shouldHandleGracefulDegradationUnderExtremeLoad() throws Exception {
            // Given
            when(personService.findAll()).thenReturn(List.of(personEntity));
            when(personMapper.toResponse(any(PersonEntity.class))).thenReturn(personResponse);

            // When - Testando carga extrema
            int extremeLoad = 500;
            int successfulRequests = 0;
            long startTime = System.currentTimeMillis();

            for (int i = 0; i < extremeLoad; i++) {
                try {
                    MvcResult result = mockMvc.perform(get("/persons")
                            .contentType(MediaType.APPLICATION_JSON))
                            .andReturn();
                    
                    if (result.getResponse().getStatus() == 200) {
                        successfulRequests++;
                    }
                } catch (Exception e) {
                    // Contando falhas como parte do teste de degradação
                }
            }

            long endTime = System.currentTimeMillis();
            long duration = endTime - startTime;

            // Then - Validando degradação graciosa
            double successRate = (double) successfulRequests / extremeLoad;
            assert successRate > 0.8 : "Success rate should be above 80% under extreme load, was: " + (successRate * 100) + "%";
            assert duration < 30000 : "Should complete extreme load test within 30 seconds, took: " + duration + "ms";
        }
    }

    private PersonRequest createPersonRequest() {
        AddressRequest addressRequest = new AddressRequest();
        addressRequest.setStreet("Rua das Flores, 123");
        addressRequest.setCity("São Paulo");
        addressRequest.setState("SP");
        addressRequest.setCountry("Brasil");
        addressRequest.setZipCode("01234-567");

        PersonRequest request = new PersonRequest();
        request.setName("João Silva");
        request.setAge(30);
        request.setAddress(addressRequest);
        return request;
    }

    private PersonEntity createPersonEntity() {
        AddressEntity addressEntity = AddressEntity.builder()
                .street("Rua das Flores, 123")
                .city("São Paulo")
                .state("SP")
                .country("Brasil")
                .zipCode("01234-567")
                .build();

        return PersonEntity.builder()
                .id(UUID.randomUUID())
                .name("João Silva")
                .age(30)
                .address(addressEntity)
                .build();
    }

    private PersonResponse createPersonResponse() {
        AddressResponse addressResponse = new AddressResponse(
                "Rua das Flores, 123",
                "São Paulo",
                "SP",
                "Brasil",
                "01234-567"
        );

        return new PersonResponse(
                UUID.randomUUID(),
                "João Silva",
                30,
                addressResponse
        );
    }
}