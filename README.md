# User Service Microservice

[![Java](https://img.shields.io/badge/Java-21-blue)]()
[![Spring Boot](https://img.shields.io/badge/SpringBoot-3.5-green)]()

A Java 21 microservice built with Spring Boot 3.5.4 for user management.
Provides CRUD operations for User entities with pagination, caching and message broker integration.
Does not provide authentication or login logic.

## Features

- **Java 21** with Spring Boot 3.5.4
- **CRUD REST APIs** with pagination for User entities
- **MySQL database** with JPA/Hibernate
  - Fits well into a relational model. Even though the current model is simple with not too many dependencies, a user management service might have other relations as well, for example Role management
  - Mysql is also good at querying/filtering specific columns, as opposed to no-sql databases
- **No Security layer**
  - Though there is a Security Config not to block the requests
- **Message broker integration** for users updates, using RabbitMQ with outbox pattern
  - This helps other services to listen to User Entity changes
  - Having outbox pattern ensures changes to user entities are contained into one transaction
  - Has a retry mechanism to ensure messages are getting sent
  - Cleanups all processed messages older than 7 days
- **Caching** with Caffeine
  - To ensure the database is not hit for every listing/filtering
  - Did not add it for single entries as it will not be that impactful
- **OpenAPI/Swagger Documentation**
  - To make it easier to test 
  - To have the OpenAPI documentation to export for external usage
- **Actuator endpoints** for monitoring 
  - Easy to integrate, no necessary extra code for health checks
- **Dockerized** with docker-compose setup
  - Uses Mysql container
  - Uses RabbitMQ container
  - Uses health checks from actuator to check if the app is healthy
- **Unit and Integration testing**
  - aprox 90% coverage
- **Structured logging** with logstash
  - Preparing it for easy tracking when deployed in production
- **Other**
  - Making DTOs immutable for thread safety, safe sharing across distributed systems or prevention on accidental modifications
  - Validations on the user creations/updates requests
  - Database indexes on UserEntity to ensure low latency
- **To add more in the context of a microservice**
  - Add metrics tracker with a tool like Prometheus that would help visualize them in a tool like Grafana
  - Make the logs more structured and add extra info to them to be able to better trace requests across other microservices and monitor

## User Model

The User entity has the following structure, with a minimal validation at API request level

```json
{
  "id": "d2a7924e-765f-4949-bc4c-219c956d0f8b",
  "first_name": "Alice",
  "last_name": "Bob", 
  "nickname": "AB123",
  "password": "supersecurepassword",
  "email": "alice@bob.com",
  "country": "UK",
  "created_at": "2019-10-12T07:20:50.52Z",
  "updated_at": "2019-10-12T07:20:50.52Z"
}
```

## API Endpoints

### User Management

- `GET /api/v1/users` - Get all users with pagination and optional searchTerm. Pagination has defaults not to hit the database with a query too big
- `GET /api/v1/users/{id}` - Get user by ID
- `GET /api/v1/users/email/{email}` - Get user by email. Might be used in terms of forgotten password logic or other similar user checks
- `POST /api/v1/users` - Create new user
- `PATCH /api/v1/users/{id}` - Update user
- `DELETE /api/v1/users/{id}` - Delete user

### Query Parameters for listing

- `page` - Page number (default: 0)
- `size` - Page size (default: 10)
- `sortBy` - Sort field (default: createdAt)
- `sortDir` - Sort direction: asc/desc (default: desc)
- `searchTerm` - Search term for filtering users by any of the firstName, lastName, nickname, email, country. Only one is allowed in the format `key:value`. Ex: `firstName:Ioana`

## Message Broker Events

The service uses the outbox pattern for reliable message publishing to RabbitMQ:

- `users` queue - Receives events when a user is created, updated, or deleted
- Outbox processor ensures reliable message delivery with retry mechanism
- Configurable retry settings and polling intervals

## Prerequisites

- Docker and Docker Compose

## Quick Start

### Using Docker Compose

1. Unzip the archive
2. Navigate to the project directory
3. Run the application:

```bash
docker-compose up --build
```

This will start:
- Spring Boot application on port 8080
- MySQL database on port 3307 (not to conflict with your potential local mysql databases)
- RabbitMQ on port 5672 (management UI on port 15672)
- Check http://localhost:8080/swagger-ui.html to see and test the APIs

## API Documentation

The API is documented using OpenAPI/Swagger:

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

## Monitoring

- Actuator endpoints available at /actuator
- RabbitMQ Management UI: http://localhost:15672 (guest/guest)
- Application logs available in the Docker container

## Configuration Properties

Key application properties (configurable via environment variables):

```yaml
userservice:
  messaging:
    users-queue: users
    outbox:
      max-retries: 3
      processing-timeout-minutes: 5
      polling-interval-cron: "0/1 * * * * *"
      polling-failed-interval-cron: "* 0/5 * * * *"
      cleanupRetentionDays: 7  # Keep messages for 7 days
      cleanupIntervalCron: "0 0 1 * * ?"
```

### Logs

View application logs:

```bash
docker-compose logs app
```

View database logs:

```bash
docker-compose logs mysql
```

View RabbitMQ logs:

```bash
docker-compose logs rabbitmq
```