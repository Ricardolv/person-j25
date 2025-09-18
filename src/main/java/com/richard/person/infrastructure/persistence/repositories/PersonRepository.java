package com.richard.person.infrastructure.persistence.repositories;

import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PersonRepository extends JpaRepository<PersonEntity, UUID> {
}
