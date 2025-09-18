package com.richard.person.infrastructure.messaging.mapper;

import com.richard.person.infrastructure.messaging.dto.PersonMessage;
import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import org.mapstruct.Mapper;
import org.mapstruct.NullValueCheckStrategy;

@Mapper( componentModel = "spring",
        nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface PersonMessageMapper {

    PersonMessage toMessage(PersonEntity entity);
}
