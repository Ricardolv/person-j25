# Cadastro Pessoas - Spring Boot Hexagonal com Docker

## Visão Geral
Projeto monolítico para cadastro de pessoas e endereços, usando arquitetura hexagonal simplificada, PostgreSQL, Redis (cache), RabbitMQ (messaging via Camel).

## Tecnologias
- Spring Boot 3.3.5, JDK 25
- PostgreSQL, Redis, RabbitMQ
- Apache Camel para RabbitMQ
- MapStruct para mappers
- Docker Compose para orquestração

## Execução
1. Construa a imagem: `mvn jib:build`
2. Inicie serviços: `docker-compose up -d`
3. API: http://localhost:8080/persons
    - POST: `{ "name": "João", "age": 30, "address": { "street": "Rua X", "city": "SP", "state": "SP", "zipCode": "12345-678" } }`
    - GET: /persons/{id}
4. Parar: `docker-compose down`

## Health Checks
- App: http://localhost:8080/actuator/health
- RabbitMQ UI: http://localhost:15672 (guest/guest)