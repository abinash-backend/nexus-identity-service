# Nexus Identity Service

The **Nexus Identity Service** is the authentication and identity management component of the Nexus platform. It handles user registration, authentication, JWT token generation, and user management while serving as the trusted identity provider for all other services.

---

## Architecture Role

The Identity Service is responsible for authenticating users and issuing JWT access tokens used throughout the Nexus ecosystem.

```text
Client
   │
   ▼
API Gateway
   │
   ▼
Identity Service
   │
   ├── PostgreSQL
   │
   └── Kafka (user-events)
```

After successful authentication, the service generates JWT access tokens that are validated by the API Gateway and downstream services.

---

## Features

### User Registration

Create new user accounts with secure credential storage.

### User Authentication

Authenticate users and issue JWT access tokens.

### JWT Token Management

Generate and validate JWT tokens containing user identity claims.

### User Management

Custom Spring Security UserDetailsService implementation for user lookup and authentication.

### Event Publishing

Publishes user lifecycle events to Kafka for asynchronous processing.

### Service Discovery

Registers with Eureka for dynamic service discovery.

### Database Versioning

Uses Flyway migrations to manage database schema changes.

---

## Technology Stack

| Technology           | Version     |
| -------------------- | ----------- |
| Java                 | 21          |
| Spring Boot          | 3.5.14      |
| Spring Security      | Latest      |
| JJWT                 | 0.12.5      |
| Spring Data JPA      | Latest      |
| Hibernate            | 6.6         |
| PostgreSQL           | 17          |
| Flyway               | Latest      |
| Spring Kafka         | Latest      |
| Eureka Client        | Netflix OSS |
| Spring Boot Actuator | Latest      |
| Lombok               | Latest      |
| Jakarta Validation   | Latest      |

---

## Service Information

| Property      | Value            |
| ------------- | ---------------- |
| Service Name  | IDENTITY-SERVICE |
| Port          | 8081             |
| Database      | PostgreSQL       |
| Database Name | identity_db      |
| Database Port | 5433             |
| Kafka Topic   | user-events      |

---

## Responsibilities

* User registration
* User authentication
* JWT access token generation
* JWT validation support
* User identity management
* User event publishing
* Credential verification

---

## REST API

### Register User

```http
POST /api/v1/auth/register
```

Creates a new user account.

#### Request Example

```json
{
  "name": "John Doe",
  "email": "john@example.com",
  "password": "password123"
}
```

---

### Login User

```http
POST /api/v1/auth/login
```

Authenticates a user and returns a JWT access token.

#### Request Example

```json
{
  "email": "john@example.com",
  "password": "password123"
}
```

#### Response Example

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

---

## API Summary

| Method | Endpoint                | Access |
| ------ | ----------------------- | ------ |
| POST   | `/api/v1/auth/register` | Public |
| POST   | `/api/v1/auth/login`    | Public |

---

## Authentication Flow

```text
1. User Registers
          │
          ▼
2. User Logs In
          │
          ▼
3. Identity Service Validates Credentials
          │
          ▼
4. JWT Token Generated
          │
          ▼
5. Token Returned To Client
          │
          ▼
6. Client Uses Token For Future Requests
```

---

## JWT Structure

Generated access tokens contain identity information required by downstream services.

### Example Claims

```json
{
  "sub": "john@example.com",
  "userId": 1,
  "iat": 1710000000,
  "exp": 1710003600
}
```

### Authorization Header

```http
Authorization: Bearer <access-token>
```

---

## Event Publishing

The service publishes user-related events to Kafka.

### Kafka Topic

```text
user-events
```

### Event Triggers

* User Registered
* User Profile Updated
* User Status Changed

These events can be consumed by:

* Notification Service
* Analytics Services
* Future downstream consumers

---

## Database Schema Management

Flyway manages all schema migrations.

### Applied Migrations

| Version | Description                        |
| ------- | ---------------------------------- |
| V1      | Initial schema                     |
| V2      | Additional columns and constraints |

Migration files are located in:

```text
src/main/resources/db/migration
```

---

## Prerequisites

Before starting the service, ensure the following dependencies are available:

| Dependency       | Port |
| ---------------- | ---- |
| Discovery Server | 8761 |
| PostgreSQL       | 5433 |
| Kafka            | 9092 |

Requirements:

* Java 21+
* Maven 3.9+
* PostgreSQL 17+
* Apache Kafka

---

## Getting Started

### Clone Repository

```bash
git clone https://github.com/abinash-backend/nexus-identity-service.git

cd nexus-identity-service
```

### Configure Environment Variables

```bash
export DB_USERNAME=postgres
export DB_PASSWORD=password
export JWT_SECRET=your-secret-key
```

### Run Application

```bash
./mvnw spring-boot:run
```

Service starts on:

```text
http://localhost:8081
```

---

## Configuration

```yaml
server:
  port: 8081

spring:
  application:
    name: IDENTITY-SERVICE

  datasource:
    url: jdbc:postgresql://localhost:5433/identity_db
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

  jpa:
    hibernate:
      ddl-auto: validate

  flyway:
    enabled: true

  kafka:
    bootstrap-servers: localhost:9092

jwt:
  secret: ${JWT_SECRET}

eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
```

---

## Environment Variables

| Variable    | Required | Description                                              |
| ----------- | -------- | -------------------------------------------------------- |
| DB_USERNAME | Yes      | PostgreSQL username                                      |
| DB_PASSWORD | Yes      | PostgreSQL password                                      |
| JWT_SECRET  | Yes      | Shared JWT signing secret used across the Nexus platform |

---

## Monitoring

Spring Boot Actuator endpoints are enabled for health checks and operational monitoring.

Example:

```http
GET /actuator/health
```

---

## Nexus Platform Services

| Service                    | Responsibility                 |
| -------------------------- | ------------------------------ |
| nexus-discovery-server     | Service Registry               |
| nexus-api-gateway          | Request Routing & Security     |
| nexus-identity-service     | Authentication & Authorization |
| nexus-task-service         | Task Management                |
| nexus-execution-service    | Task Execution                 |
| nexus-notification-service | Notifications                  |

---

## Security Considerations

* Passwords are securely hashed before storage.
* JWT tokens are signed using a shared secret key.
* Authentication endpoints are publicly accessible.
* Business endpoints are protected by JWT authentication.
* User identity is propagated through JWT claims.

---

## License

This project is part of the **Nexus Microservices Platform** and is intended for educational, learning, and portfolio purposes.
