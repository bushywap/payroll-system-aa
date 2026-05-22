# Payroll System

Spring Boot payroll application for employee management, attendance, leave, loans, and payroll processing.

## Requirements

- Java 21
- Maven 3.9+
- MySQL (database name: `eacdb` by default)

## Configuration

Copy settings from `src/main/resources/application.properties` and update:

- `spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password`
- `spring.mail.username`, `spring.mail.password` (use a Gmail [App Password](https://support.google.com/accounts/answer/185833) if 2FA is enabled)

## Run locally

```bash
./mvnw spring-boot:run
```

App context path: `/payroll-system`

## Repository

https://github.com/bushywap/payroll-system-capstone
