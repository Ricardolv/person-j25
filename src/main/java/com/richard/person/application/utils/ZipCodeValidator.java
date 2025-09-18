package com.richard.person.application.utils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ZipCodeValidator {

    private static final String ZIP_CODE_PATTERN = "\\d{5}-\\d{3}";

    public static void validate(String zipCode) {
        log.info("ZipCodeValidator.validate - Validando CEP: {}", zipCode);
        
        if (zipCode == null || !zipCode.matches(ZIP_CODE_PATTERN)) {
            log.error("ZipCodeValidator.validate - CEP inválido: {}. Padrão esperado: 12345-678", zipCode);
            throw new IllegalArgumentException("Invalid ZIP code format. Expected: 12345-678");
        }
        
        log.info("ZipCodeValidator.validate - CEP válido: {}", zipCode);
    }

}
