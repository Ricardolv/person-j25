package com.richard.person.infrastructure.resource.mapper;

import com.richard.person.infrastructure.persistence.entities.PersonEntity;
import com.richard.person.infrastructure.resource.request.PersonRequest;
import com.richard.person.infrastructure.resource.response.PersonResponse;
import org.mapstruct.Mapper;
import org.mapstruct.NullValueCheckStrategy;

@Mapper( componentModel = "spring",
    nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS
)
public interface PersonMapper {

    PersonEntity toEntity(PersonRequest request);
    
    PersonResponse toResponse(PersonEntity entity);

}
