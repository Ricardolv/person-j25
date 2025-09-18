package com.richard.person.infrastructure.messaging.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AddressMessage {

    private String street;
    private String city;
    private String state;
    private String country;
    private String zipCode;

}

