# webshop

Small Spring Boot service (Java 21, Maven) used to practise CI/CD.

## Requirements
- Java 21 (`java -version` and `javac -version` must both say 21)
- Maven 3.9+ (`mvn -v` must also show Java 21)

## Commands
```bash
mvn test                  # run unit + integration tests
mvn verify                # tests + build the jar (target/webshop-0.0.1-SNAPSHOT.jar)
mvn spring-boot:run       # start the app on http://localhost:8080
```

## Try it
```bash
curl http://localhost:8080/api/products
curl http://localhost:8080/api/products/1
curl -X POST http://localhost:8080/api/orders/total \
     -H "Content-Type: application/json" -d '{"productIds":[1,3]}'
curl http://localhost:8080/actuator/health
```
