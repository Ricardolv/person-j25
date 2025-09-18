package com.richard.person.infrastructure.resource;


import com.richard.person.domain.PersonService;
import com.richard.person.infrastructure.resource.mapper.PersonMapper;
import com.richard.person.infrastructure.resource.request.PersonRequest;
import com.richard.person.infrastructure.resource.response.PersonResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/persons")
public class PersonResource {

    private final PersonService personService;
    private final PersonMapper personMapper;

    @PostMapping
    public ResponseEntity<Void> create(@RequestBody PersonRequest request) {
        log.info("PersonResource.create - Iniciando criação de pessoa: {}", request);

        var entity = personMapper.toEntity(request);
        log.info("PersonResource.create - Entidade mapeada: {}", entity);

        personService.create(entity);
        log.info("PersonResource.create - Pessoa criada com sucesso");
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<PersonResponse>> persons() {
        return ResponseEntity.ok(
                personService.findAll()
                        .stream()
                        .map(personMapper::toResponse)
                        .collect(Collectors.toList())
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<PersonResponse> findById(@PathVariable UUID id) {
        return personService.findById(id)
                            .map(personMapper::toResponse)
                            .map(ResponseEntity::ok)
                            .orElse(ResponseEntity.notFound().build());
    }



}
