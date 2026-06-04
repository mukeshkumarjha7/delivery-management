# Delivery Management Service — FuelPanda

A REST API service for real-time fleet, driver, and delivery tracking for a fuel logistics company.

## Overview

The service tracks a fleet of vehicles, their assigned drivers, and fuel delivery orders. 

## Domain

- **Driver** — A person who operates a vehicle and fulfills delivery orders during a shift
- **Vehicle** — A company-owned truck assigned to a driver for a given day
- **Order** — A delivery task with a destination (Hub or Terminal), product, and assigned quantity in gallons
- **Order Item** — A specific product and quantity within an order

## Tech Stack

- Java 17
- Spring Boot 4
- PostgreSQL
- Flyway (database migrations)
- Docker Compose (local development)

## Getting Started

### Prerequisites

- Java 17+
- Docker

### Run locally

```bash
# Start PostgreSQL
docker compose up -d

# Compile and run
./gradlew bootRun
```

### Compile only

```bash
./gradlew compileJava
```

## API Endpoints

### Drivers
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/drivers` | List all drivers |
| GET | `/api/drivers/{id}` | Get driver by ID |
| POST | `/api/drivers` | Create a new driver |
| PUT | `/api/drivers/{id}` | Update driver details |

### Vehicles
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/vehicles` | List all vehicles |
| GET | `/api/vehicles/{id}` | Get vehicle by ID |
| POST | `/api/vehicles` | Register a new vehicle |
| PUT | `/api/vehicles/{id}` | Update vehicle details |

### Orders
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/orders` | List all orders |
| GET | `/api/orders/{id}` | Get order by ID |
| GET | `/api/orders/driver/{driverId}` | Get orders for a driver |
| POST | `/api/orders?driverId=&vehicleId=` | Create a new order with items |
| POST | `/api/orders/{id}/complete` | Mark order as completed |
