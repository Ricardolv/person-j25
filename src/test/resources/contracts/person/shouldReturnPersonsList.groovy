package contracts.person

import org.springframework.cloud.contract.spec.Contract

Contract.make {
    description "Should return persons list"
    
    request {
        method GET()
        url "/persons"
        headers {
            accept(applicationJson())
        }
    }
    
    response {
        status OK()
        headers {
            contentType(applicationJson())
        }
        body([
            [
                id: $(regex('[a-f0-9-]{36}')),
                name: "João Silva",
                age: 30,
                address: [
                    street: "Rua das Flores, 123",
                    city: "São Paulo",
                    state: "SP",
                    country: "Brasil",
                    zipCode: "01234-567"
                ]
            ]
        ])
    }
}