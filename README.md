# Cadastro Pessoas - Spring Boot Hexagonal com Docker

## Visão Geral
Projeto monolítico para cadastro de pessoas e endereços, usando arquitetura hexagonal simplificada, PostgreSQL, Redis (cache), RabbitMQ (messaging via Camel).

## Tecnologias
- Spring Boot 3.3.5, JDK 25
- PostgreSQL, Redis, RabbitMQ
- Apache Camel para RabbitMQ
- MapStruct para mappers
- Docker Compose para orquestração

## Arquitetura

### Estrutura do Projeto
O projeto segue os princípios da arquitetura hexagonal (ports and adapters):

```
src/main/java/com/richard/person/
├── PersonApplication.java          # Classe principal Spring Boot
├── application/                    # Camada de aplicação
│   ├── config/                    # Configurações
│   ├── exceptions/                # Exceções customizadas
│   └── utils/                     # Utilitários (ZipCodeValidator)
├── domain/                        # Camada de domínio
│   └── PersonService.java         # Serviço principal de negócio
└── infrastructure/                # Camada de infraestrutura
    ├── messaging/                 # Integração com RabbitMQ
    │   ├── dto/                   # DTOs para mensageria
    │   ├── mapper/                # Mappers para mensagens
    │   └── route/                 # Rotas Apache Camel
    ├── persistence/               # Persistência de dados
    │   ├── entities/              # Entidades JPA
    │   └── repositories/          # Repositórios Spring Data
    └── resource/                  # Controllers REST
        ├── mapper/                # Mappers REST
        ├── request/               # DTOs de requisição
        └── response/              # DTOs de resposta
```

### Componentes Principais

#### 1. PersonResource (Controller)
- **Responsabilidade**: Exposição da API REST
- **Endpoints**:
  - `POST /persons` - Criação de pessoa
  - `GET /persons` - Listagem de pessoas
  - `GET /persons/{id}` - Busca por ID
- **Dependências**: PersonService, PersonMapper

#### 2. PersonService (Domínio)
- **Responsabilidade**: Lógica de negócio principal
- **Funcionalidades**:
  - Validação de CEP
  - Persistência no banco
  - Envio de mensagens para RabbitMQ
  - Cache com Redis (@Cacheable)
- **Dependências**: PersonRepository, PersonMessageMapper, ProducerTemplate

#### 3. PersonRoute (Apache Camel)
- **Responsabilidade**: Roteamento de mensagens
- **Rotas**:
  - `direct:sendPersonCreated` → `spring-rabbitmq:person-created`
  - `spring-rabbitmq:person-created` → Processamento de mensagens
- **Funcionalidades**: Serialização/deserialização JSON, logging

#### 4. PersonEntity (Persistência)
- **Responsabilidade**: Representação da entidade no banco
- **Relacionamentos**: Embedded AddressEntity
- **Anotações**: JPA (@Entity, @Table, @Embedded)

#### 5. Mappers (MapStruct)
- **PersonMapper**: Request/Response ↔ Entity
- **PersonMessageMapper**: Entity ↔ Message

## Diagramas de Sequência dos Endpoints

### 1. POST /persons - Criação de Pessoa

```mermaid
sequenceDiagram
    participant Client as Cliente
    participant PR as PersonResource
    participant PM as PersonMapper
    participant PS as PersonService
    participant ZV as ZipCodeValidator
    participant Repo as PersonRepository
    participant PMM as PersonMessageMapper
    participant PT as ProducerTemplate
    participant Route as PersonRoute
    participant RMQ as RabbitMQ

    Client->>PR: POST /persons
    Note over Client,PR: PersonRequest JSON<br/>{ name, age, address }
    
    PR->>PR: log("Iniciando criação de pessoa")
    PR->>PM: toEntity(request)
    PM-->>PR: PersonEntity
    PR->>PR: log("Entidade mapeada")
    
    PR->>PS: create(entity)
    
    PS->>PS: log("Iniciando criação")
    PS->>PS: isNull(person) ? throw Exception
    PS->>PS: log("Validando CEP")
    PS->>ZV: validate(zipCode)
    ZV-->>PS: Validação OK
    PS->>PS: log("CEP válido")
    
    PS->>PS: log("Salvando no banco")
    PS->>Repo: save(entity)
    Repo-->>PS: PersonEntity (com ID)
    PS->>PS: log("Pessoa salva com ID")
    
    PS->>PS: log("Mapeando para mensagem")
    PS->>PMM: toMessage(entity)
    PMM-->>PS: PersonMessage
    PS->>PS: log("Mensagem mapeada")
    
    PS->>PS: log("Enviando para RabbitMQ")
    PS->>PT: sendBody("direct:sendPersonCreated", message)
    
    PT->>Route: Rota direct:sendPersonCreated
    Route->>Route: log("Recebendo mensagem para envio")
    Route->>Route: marshal(JSON)
    Route->>Route: log("Mensagem serializada")
    Route->>RMQ: Enviar para queue "person-created"
    Route->>Route: log("Mensagem enviada com sucesso")
    
    PS->>PS: log("Mensagem enviada com sucesso")
    PS-->>PR: void (sucesso)
    PR->>PR: log("Pessoa criada com sucesso")
    PR-->>Client: 204 No Content
    
    Note over RMQ: Processamento assíncrono<br/>da mensagem
```

### 2. GET /persons - Listagem de Pessoas

```mermaid
sequenceDiagram
    participant Client as Cliente
    participant PR as PersonResource
    participant PS as PersonService
    participant Cache as Redis
    participant Repo as PersonRepository
    participant PM as PersonMapper

    Client->>PR: GET /persons
    
    PR->>PS: findAll()
    
    PS->>Cache: @Cacheable("persons", key="'all'")
    Cache-->>PS: Cache miss/hit
    
    alt Cache Miss
        PS->>Repo: findAll()
        Repo-->>PS: List<PersonEntity>
        PS->>Cache: Armazenar no cache
    else Cache Hit
        Cache-->>PS: List<PersonEntity> (cached)
    end
    
    PS-->>PR: List<PersonEntity>
    
    PR->>PR: stream().map(personMapper::toResponse)
    loop Para cada PersonEntity
        PR->>PM: toResponse(entity)
        PM-->>PR: PersonResponse
    end
    PR->>PR: collect(Collectors.toList())
    
    PR-->>Client: 200 OK + List<PersonResponse>
    Note over Client,PR: JSON Array com pessoas
```

### 3. GET /persons/{id} - Busca por ID

```mermaid
sequenceDiagram
    participant Client as Cliente
    participant PR as PersonResource
    participant PS as PersonService
    participant Cache as Redis
    participant Repo as PersonRepository
    participant PM as PersonMapper

    Client->>PR: GET /persons/{id}
    Note over Client,PR: UUID no path
    
    PR->>PS: findById(id)
    
    PS->>PS: isNull(id) ? throw Exception
    PS->>Cache: @Cacheable("persons", key="#id")
    Cache-->>PS: Cache miss/hit
    
    alt Cache Miss
        PS->>Repo: findById(id)
        Repo-->>PS: Optional<PersonEntity>
        PS->>Cache: Armazenar no cache (se presente)
    else Cache Hit
        Cache-->>PS: Optional<PersonEntity> (cached)
    end
    
    PS-->>PR: Optional<PersonEntity>
    
    alt Pessoa Encontrada
        PR->>PM: toResponse(entity)
        PM-->>PR: PersonResponse
        PR-->>Client: 200 OK + PersonResponse
        Note over Client,PR: JSON com dados da pessoa
    else Pessoa Não Encontrada
        PR-->>Client: 404 Not Found
    end
```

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

## Funcionalidades Implementadas

### ✅ Validações
- Validação de CEP no formato brasileiro
- Validação de campos obrigatórios
- Tratamento de exceções

### ✅ Cache
- Cache Redis para consultas (`findAll()` e `findById()`)
- Configuração automática via Spring Boot

### ✅ Mensageria
- Publicação de eventos de criação via RabbitMQ
- Processamento assíncrono com Apache Camel
- Serialização/deserialização JSON automática

### ✅ Persistência
- PostgreSQL com JPA/Hibernate
- Entidades com relacionamento embedded
- Repositórios Spring Data

### ✅ Monitoramento
- Actuator para health checks
- Logs estruturados em todas as camadas