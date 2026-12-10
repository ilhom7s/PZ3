# IConvert

Java 21, Spring Boot 4.0.10, Spring Cloud 2025.1.5, Maven.

## Запуск
1. `docker compose up -d`
2. `mvn spring-boot:run` (или запустить `IConvertApplication` из IDE)

- Health: http://localhost:8080/actuator/health
- Eureka: http://localhost:8761
- Консоль MinIO: http://localhost:9001 (minioadmin / minioadmin)

Пароли по умолчанию годятся только для локальной разработки.
Бакет MinIO автоматически не создаётся.
