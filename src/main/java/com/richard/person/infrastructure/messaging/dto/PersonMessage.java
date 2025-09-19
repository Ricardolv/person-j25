package com.richard.person.infrastructure.messaging.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PersonMessage {

    private UUID id;
    private String name;
    private int age;
    private AddressMessage address;
}
