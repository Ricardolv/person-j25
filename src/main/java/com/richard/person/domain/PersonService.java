package com.richard.person.domain;

import com.richard.person.application.utils.ZipCodeValidator;
import com.richard.person.infrastructure.messaging.mapper.PersonMessageMapper;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import com.richard.person.infrastructure.persistence.repositories.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.ProducerTemplate;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static java.util.Objects.isNull;

@Slf4j
@RequiredArgsConstructor
@Service
public class PersonService {

    public static final String DIRECT_SEND_PERSON_CREATED = "direct:sendPersonCreated";

    private final PersonRepository repository;
    private final PersonMessageMapper messageMapper;
    private final ProducerTemplate producerTemplate;

    @Transactional
    public void create(PersonEntity person) {
        log.info("PersonService.create - Iniciando criação de pessoa: {}", person);

        if (isNull(person)) {
            log.error("PersonService.create - Pessoa é nula");
            throw new IllegalArgumentException("Person cannot be null");
        }

        try {

            log.info("PersonService.create - Validando CEP: {}", person.getAddress().getZipCode());
            ZipCodeValidator.validate(person.getAddress().getZipCode());
            log.info("PersonService.create - CEP válido");
            
            log.info("PersonService.create - Salvando pessoa no banco de dados");
            var saved = repository.save(person);
            log.info("PersonService.create - Pessoa salva com ID: {}", saved.getId());
            
            log.info("PersonService.create - Mapeando para mensagem");
            var message = messageMapper.toMessage(saved);
            log.info("PersonService.create - Mensagem mapeada: {}", message);
            
            log.info("PersonService.create - Enviando mensagem para RabbitMQ");
            producerTemplate.sendBody(DIRECT_SEND_PERSON_CREATED, message);
            log.info("PersonService.create - Mensagem enviada com sucesso");
            
        } catch (Exception e) {
            log.error("PersonService.create - Erro durante criação: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Cacheable(value = "persons", key = "'all'")
    @Transactional(readOnly = true)
    public List<PersonEntity> findAll() {
        return repository.findAll();
    }

    @Cacheable(value = "persons", key = "#id")
    @Transactional(readOnly = true)
    public Optional<PersonEntity> findById(UUID id) {

        if (isNull(id)) {
            throw new IllegalArgumentException("ID cannot be null");
        }

        return repository.findById(id);
    }

}
