# Smart Locker Allocation Service

A production-ready REST API for managing smart locker units in a residential building.
Packages are allocated to the **best-fit slot** (smallest volume that physically fits the package dimensions) in a compatible temperature zone.

---

## Tech Stack

| Component      | Version      |
|----------------|--------------|
| Java           | 21           |
| Spring Boot    | 3.4.2        |
| Spring Data JPA| included     |
| H2 Database    | in-memory    |
| Bean Validation| included     |
| SpringDoc OpenAPI | 2.3.0    |
| Lombok         | included     |
| Maven          | 3.9+         |

---

## Prerequisites

- JDK 21 or later
- Maven 3.9+ (or use the included `mvnw` wrapper)

---

## Build & Run

```bash
# Clone / extract the project
cd smart-locker-service

# Build (skipping tests)
./mvnw clean package -DskipTests

# Run
./mvnw spring-boot:run
```

The service starts on **http://localhost:8080**.

### Useful URLs

| URL | Description |
|-----|-------------|
| `http://localhost:8080/swagger-ui.html` | Interactive Swagger UI |
| `http://localhost:8080/api-docs` | Raw OpenAPI JSON |
| `http://localhost:8080/h2-console` | H2 database console (JDBC URL: `jdbc:h2:mem:smartlockerdb`) |

---

## Run Tests

```bash
./mvnw test
```

---

## Quick-Start: Example curl Commands

### 1 — Register a locker unit

```bash
curl -s -X POST http://localhost:8080/api/v1/lockers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "lobby-A",
    "temperatureZone": "AMBIENT",
    "slots": [
      {"column":1,"row":1,"widthMm":300,"heightMm":400,"depthMm":500},
      {"column":1,"row":2,"widthMm":200,"heightMm":250,"depthMm":350},
      {"column":2,"row":1,"widthMm":500,"heightMm":600,"depthMm":700},
      {"column":2,"row":2,"widthMm":100,"heightMm":150,"depthMm":200}
    ]
  }' | jq .
```

### 2 — Register a chilled locker

```bash
curl -s -X POST http://localhost:8080/api/v1/lockers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "kitchen-B",
    "temperatureZone": "CHILLED",
    "slots": [
      {"column":1,"row":1,"widthMm":400,"heightMm":300,"depthMm":400},
      {"column":1,"row":2,"widthMm":250,"heightMm":200,"depthMm":300}
    ]
  }' | jq .
```

### 3 — List all lockers

```bash
curl -s http://localhost:8080/api/v1/lockers | jq .
```

### 4 — Get locker details

```bash
curl -s http://localhost:8080/api/v1/lockers/lobby-A | jq .
```

### 5 — Allocate a slot for a package

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-20241201-001",
    "recipientName": "Alice Smith",
    "widthMm": 180,
    "heightMm": 220,
    "depthMm": 300,
    "temperatureZone": "AMBIENT"
  }' | jq .
```

> The response includes a `pickupCode` (6-digit number) the resident uses at the keypad.

### 6 — Find a package by tracking number

```bash
curl -s http://localhost:8080/api/v1/packages/PKG-20241201-001 | jq .
```

### 7 — Get slot status

```bash
curl -s http://localhost:8080/api/v1/lockers/lobby-A/slots/1/2 | jq .
```

### 8 — Release a slot by tracking number (staff pickup)

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/PKG-20241201-001/release | jq .
```

### 9 — Disable a slot (maintenance)

```bash
curl -s -X PATCH http://localhost:8080/api/v1/lockers/lobby-A/slots/2/2/disable | jq .
```

### 10 — Enable a slot

```bash
curl -s -X PATCH http://localhost:8080/api/v1/lockers/lobby-A/slots/2/2/enable | jq .
```

### 11 — Release via pickup code (resident keypad simulation)

```bash
# Replace 123456 with the actual pickupCode from step 5
curl -s -X POST http://localhost:8080/api/v1/lockers/lobby-A/pickup \
  -H "Content-Type: application/json" \
  -d '{"pickupCode": "123456"}' | jq .
```

---

## Package Structure

```
com.smartlocker
├── SmartLockerApplication.java
├── config/
│   └── OpenApiConfig.java
├── controller/
│   ├── LockerController.java
│   └── PackageController.java
├── domain/
│   ├── entity/
│   │   ├── LockerUnit.java
│   │   ├── Slot.java
│   │   └── SlotOccupancy.java
│   └── enums/
│       ├── PackageStatus.java
│       ├── SlotStatus.java
│       └── TemperatureZone.java
├── dto/
│   ├── request/
│   │   ├── AllocatePackageRequest.java
│   │   ├── PickupCodeRequest.java
│   │   ├── RegisterLockerRequest.java
│   │   └── SlotDefinitionRequest.java
│   └── response/
│       ├── AllocationResponse.java
│       ├── LockerDetailResponse.java
│       ├── LockerSummaryResponse.java
│       ├── OccupancyInfo.java
│       ├── PackageLocationResponse.java
│       ├── ReleaseResponse.java
│       ├── SlotStatusResponse.java
│       └── SlotSummaryResponse.java
├── exception/
│   ├── DuplicateLockerNameException.java
│   ├── DuplicateTrackingNumberException.java
│   ├── GlobalExceptionHandler.java
│   ├── InvalidPickupCodeException.java
│   ├── InvalidSlotStateException.java
│   ├── LockerNotFoundException.java
│   ├── NoAvailableSlotException.java
│   ├── PackageNotFoundException.java
│   └── SlotNotFoundException.java
├── repository/
│   ├── LockerUnitRepository.java
│   ├── SlotOccupancyRepository.java
│   └── SlotRepository.java
└── service/
    ├── LockerService.java
    ├── PackageAllocationService.java
    └── impl/
        ├── LockerServiceImpl.java
        └── PackageAllocationServiceImpl.java
```
