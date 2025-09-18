package com.richard.person.infrastructure.messaging.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PersonMessage {

    private UUID id;
    private String name;
    private int age;
    private AddressMessage address;
}
