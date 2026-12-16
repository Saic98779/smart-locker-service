# Smart Locker Allocation Service — API Documentation

**Base URL:** `http://localhost:8080`
**Version:** 1.0.0
**Content-Type:** `application/json`
**Error format:** RFC 9457 Problem Details (`application/problem+json`)

---

## Table of Contents

1. [Domain Model](#domain-model)
2. [Enumerations](#enumerations)
3. [Error Responses (Problem Details)](#error-responses)
4. [Locker Management APIs](#locker-management-apis)
   - [Register Locker Unit](#1-register-locker-unit)
   - [List All Lockers](#2-list-all-lockers)
   - [Get Locker Details](#3-get-locker-details)
   - [Get Slot Status](#4-get-slot-status)
   - [Disable a Slot](#5-disable-a-slot)
   - [Enable a Slot](#6-enable-a-slot)
   - [Release via Pickup Code (Bonus)](#7-release-via-pickup-code)
5. [Package Allocation APIs](#package-allocation-apis)
   - [Allocate a Slot](#8-allocate-a-slot)
   - [Release by Tracking Number](#9-release-by-tracking-number)
   - [Find Package](#10-find-package)
6. [Complete Test Payloads](#complete-test-payloads)

---

## Domain Model

### LockerUnit
A physical locker cabinet identified by a unique name (e.g., `"lobby-A"`).

| Field           | Type            | Description                              |
|-----------------|-----------------|------------------------------------------|
| `id`            | Long            | Auto-generated identifier                |
| `name`          | String          | Unique locker name                       |
| `temperatureZone` | TemperatureZone | The temperature environment of the unit |
| `slots`         | List\<Slot\>    | The fixed grid of slots inside the unit  |

### Slot
A single storage compartment within a locker unit, addressed by `(column, row)`.

| Field      | Type        | Description                                           |
|------------|-------------|-------------------------------------------------------|
| `column`   | int         | Column index (1-based)                                |
| `row`      | int         | Row index (1-based)                                   |
| `widthMm`  | int         | Internal width in millimetres                         |
| `heightMm` | int         | Internal height in millimetres                        |
| `depthMm`  | int         | Internal depth in millimetres                         |
| `status`   | SlotStatus  | AVAILABLE, OCCUPIED, or DISABLED                      |

### SlotOccupancy
A record of a package stored in a slot. Retained after pickup for audit history.

| Field           | Type            | Description                                      |
|-----------------|-----------------|--------------------------------------------------|
| `trackingNumber`| String          | Unique package tracking number                   |
| `recipientName` | String          | Name of the package recipient                    |
| `widthMm`       | int             | Package width in millimetres                     |
| `heightMm`      | int             | Package height in millimetres                    |
| `depthMm`       | int             | Package depth in millimetres                     |
| `temperatureZone`| TemperatureZone| Required temperature zone of the package         |
| `storedAt`      | LocalDateTime   | When the package was placed in the locker        |
| `pickedUpAt`    | LocalDateTime   | When the package was collected (null = still in locker) |
| `pickupCode`    | String          | 6-digit code for keypad release                  |

---

## Enumerations

### TemperatureZone
| Value     | Description                    |
|-----------|--------------------------------|
| `AMBIENT` | Room temperature (dry goods)   |
| `CHILLED` | Refrigerated (grocery items)   |
| `FROZEN`  | Frozen food                    |

### SlotStatus
| Value       | Description                              |
|-------------|------------------------------------------|
| `AVAILABLE` | Empty and ready to receive a package     |
| `OCCUPIED`  | A package is currently stored here       |
| `DISABLED`  | Out of service (e.g., maintenance)       |

### PackageStatus
| Value       | Description                            |
|-------------|----------------------------------------|
| `STORED`    | Package is currently in the locker     |
| `PICKED_UP` | Package has been collected             |

---

## Error Responses

All errors follow [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457):

```json
{
  "type": "about:blank",
  "title": "Locker Not Found",
  "status": 404,
  "detail": "Locker not found: 'ghost-locker'",
  "instance": "/api/v1/lockers/ghost-locker",
  "timestamp": "2024-12-01T10:00:00.000Z"
}
```

### HTTP Status Codes

| Status | When                                               |
|--------|----------------------------------------------------|
| `400`  | Invalid pickup code format or bad request data     |
| `404`  | Locker, slot, or package not found                 |
| `409`  | Duplicate locker name or tracking number           |
| `422`  | No available slot, invalid slot state transition   |
| `400`  | Bean validation failure (includes `errors` array)  |

**Validation error example:**
```json
{
  "type": "about:blank",
  "title": "Validation Failed",
  "status": 400,
  "detail": "One or more fields have invalid values",
  "instance": "/api/v1/packages/allocate",
  "timestamp": "2024-12-01T10:00:00.000Z",
  "errors": [
    "recipientName: Recipient name is required",
    "temperatureZone: Temperature zone is required"
  ]
}
```

---

## Locker Management APIs

---

### 1. Register Locker Unit

Creates a new locker unit with a temperature zone and a list of slot definitions.

**Endpoint:** `POST /api/v1/lockers`
**Status:** `201 Created`

**Request Body:**

| Field             | Type                       | Required | Description                        |
|-------------------|----------------------------|----------|------------------------------------|
| `name`            | String                     | Yes      | Unique locker name                 |
| `temperatureZone` | TemperatureZone            | Yes      | AMBIENT, CHILLED, or FROZEN        |
| `slots`           | List\<SlotDefinitionRequest\> | Yes   | At least one slot required         |

**SlotDefinitionRequest:**

| Field      | Type | Required | Constraints |
|------------|------|----------|-------------|
| `column`   | int  | Yes      | >= 1        |
| `row`      | int  | Yes      | >= 1        |
| `widthMm`  | int  | Yes      | >= 1        |
| `heightMm` | int  | Yes      | >= 1        |
| `depthMm`  | int  | Yes      | >= 1        |

**Request Example:**
```json
{
  "name": "lobby-A",
  "temperatureZone": "AMBIENT",
  "slots": [
    {"column": 1, "row": 1, "widthMm": 300, "heightMm": 400, "depthMm": 500},
    {"column": 1, "row": 2, "widthMm": 200, "heightMm": 250, "depthMm": 350},
    {"column": 2, "row": 1, "widthMm": 500, "heightMm": 600, "depthMm": 700},
    {"column": 2, "row": 2, "widthMm": 100, "heightMm": 150, "depthMm": 200}
  ]
}
```

**Response Example:**
```json
{
  "id": 1,
  "name": "lobby-A",
  "temperatureZone": "AMBIENT",
  "totalSlots": 4,
  "availableSlots": 4,
  "occupiedSlots": 0,
  "disabledSlots": 0,
  "slots": [
    {"column": 1, "row": 1, "widthMm": 300, "heightMm": 400, "depthMm": 500, "status": "AVAILABLE"},
    {"column": 1, "row": 2, "widthMm": 200, "heightMm": 250, "depthMm": 350, "status": "AVAILABLE"},
    {"column": 2, "row": 1, "widthMm": 500, "heightMm": 600, "depthMm": 700, "status": "AVAILABLE"},
    {"column": 2, "row": 2, "widthMm": 100, "heightMm": 150, "depthMm": 200, "status": "AVAILABLE"}
  ]
}
```

**Error Cases:**

| Condition                     | Status | Title                    |
|-------------------------------|--------|--------------------------|
| Name already exists           | 409    | Duplicate Locker Name    |
| Duplicate (column,row) in request | 422 | Invalid Slot State      |
| Validation failure            | 400    | Validation Failed        |

---

### 2. List All Lockers

Returns a summary of all registered locker units.

**Endpoint:** `GET /api/v1/lockers`
**Status:** `200 OK`

**Response Example:**
```json
[
  {
    "id": 1,
    "name": "lobby-A",
    "temperatureZone": "AMBIENT",
    "totalSlots": 4,
    "availableSlots": 3,
    "occupiedSlots": 1,
    "disabledSlots": 0
  },
  {
    "id": 2,
    "name": "kitchen-B",
    "temperatureZone": "CHILLED",
    "totalSlots": 2,
    "availableSlots": 2,
    "occupiedSlots": 0,
    "disabledSlots": 0
  }
]
```

---

### 3. Get Locker Details

Returns full details of a specific locker, including all slot information.

**Endpoint:** `GET /api/v1/lockers/{lockerName}`
**Status:** `200 OK`

**Path Parameters:**

| Parameter   | Type   | Description      |
|-------------|--------|------------------|
| `lockerName`| String | The locker name  |

**Response Example:**
```json
{
  "id": 1,
  "name": "lobby-A",
  "temperatureZone": "AMBIENT",
  "totalSlots": 4,
  "availableSlots": 3,
  "occupiedSlots": 1,
  "disabledSlots": 0,
  "slots": [
    {"column": 1, "row": 1, "widthMm": 300, "heightMm": 400, "depthMm": 500, "status": "OCCUPIED"},
    {"column": 1, "row": 2, "widthMm": 200, "heightMm": 250, "depthMm": 350, "status": "AVAILABLE"},
    {"column": 2, "row": 1, "widthMm": 500, "heightMm": 600, "depthMm": 700, "status": "AVAILABLE"},
    {"column": 2, "row": 2, "widthMm": 100, "heightMm": 150, "depthMm": 200, "status": "AVAILABLE"}
  ]
}
```

**Error Cases:**

| Condition          | Status | Title              |
|--------------------|--------|--------------------|
| Locker not found   | 404    | Locker Not Found   |

---

### 4. Get Slot Status

Returns the current state of a specific slot. If the slot is occupied, includes full package and occupancy information.

**Endpoint:** `GET /api/v1/lockers/{lockerName}/slots/{column}/{row}`
**Status:** `200 OK`

**Path Parameters:**

| Parameter   | Type   | Constraints | Description          |
|-------------|--------|-------------|----------------------|
| `lockerName`| String |             | The locker name      |
| `column`    | int    | >= 1        | Slot column index    |
| `row`       | int    | >= 1        | Slot row index       |

**Response — Available slot:**
```json
{
  "lockerName": "lobby-A",
  "column": 1,
  "row": 2,
  "widthMm": 200,
  "heightMm": 250,
  "depthMm": 350,
  "status": "AVAILABLE",
  "occupancy": null
}
```

**Response — Occupied slot:**
```json
{
  "lockerName": "lobby-A",
  "column": 1,
  "row": 1,
  "widthMm": 300,
  "heightMm": 400,
  "depthMm": 500,
  "status": "OCCUPIED",
  "occupancy": {
    "trackingNumber": "PKG-20241201-001",
    "recipientName": "Alice Smith",
    "widthMm": 180,
    "heightMm": 220,
    "depthMm": 300,
    "temperatureZone": "AMBIENT",
    "storedAt": "2024-12-01T09:30:00",
    "pickupCode": "483921"
  }
}
```

**Error Cases:**

| Condition         | Status | Title            |
|-------------------|--------|------------------|
| Locker not found  | 404    | Locker Not Found |
| Slot not found    | 404    | Slot Not Found   |

---

### 5. Disable a Slot

Takes an AVAILABLE slot out of service. Disabled slots cannot be allocated to new packages.

**Endpoint:** `PATCH /api/v1/lockers/{lockerName}/slots/{column}/{row}/disable`
**Status:** `200 OK`

**Response Example:**
```json
{
  "lockerName": "lobby-A",
  "column": 2,
  "row": 2,
  "widthMm": 100,
  "heightMm": 150,
  "depthMm": 200,
  "status": "DISABLED",
  "occupancy": null
}
```

**Error Cases:**

| Condition               | Status | Title               |
|-------------------------|--------|---------------------|
| Locker not found        | 404    | Locker Not Found    |
| Slot not found          | 404    | Slot Not Found      |
| Slot is OCCUPIED        | 422    | Invalid Slot State  |
| Slot is already DISABLED| 422    | Invalid Slot State  |

---

### 6. Enable a Slot

Re-enables a DISABLED slot, making it AVAILABLE for new package allocations.

**Endpoint:** `PATCH /api/v1/lockers/{lockerName}/slots/{column}/{row}/enable`
**Status:** `200 OK`

**Response Example:**
```json
{
  "lockerName": "lobby-A",
  "column": 2,
  "row": 2,
  "widthMm": 100,
  "heightMm": 150,
  "depthMm": 200,
  "status": "AVAILABLE",
  "occupancy": null
}
```

**Error Cases:**

| Condition          | Status | Title               |
|--------------------|--------|---------------------|
| Locker not found   | 404    | Locker Not Found    |
| Slot not found     | 404    | Slot Not Found      |
| Slot is not DISABLED | 422  | Invalid Slot State  |

---

### 7. Release via Pickup Code

Simulates a resident entering a 6-digit code at the locker keypad. If valid, the slot is released.

**Endpoint:** `POST /api/v1/lockers/{lockerName}/pickup`
**Status:** `200 OK`

**Request Body:**

| Field        | Type   | Required | Constraints               |
|--------------|--------|----------|---------------------------|
| `pickupCode` | String | Yes      | Exactly 6 numeric digits  |

**Request Example:**
```json
{
  "pickupCode": "483921"
}
```

**Response Example:**
```json
{
  "trackingNumber": "PKG-20241201-001",
  "lockerName": "lobby-A",
  "column": 1,
  "row": 1,
  "pickedUpAt": "2024-12-01T14:22:10"
}
```

**Error Cases:**

| Condition                  | Status | Title                |
|----------------------------|--------|----------------------|
| Locker not found           | 404    | Locker Not Found     |
| Code not found / invalid   | 400    | Invalid Pickup Code  |
| Code format invalid        | 400    | Validation Failed    |

---

## Package Allocation APIs

---

### 8. Allocate a Slot

Finds the **best-fit** available slot for the package and assigns it.

**Best-fit algorithm:**
Among all AVAILABLE slots in lockers with a matching `temperatureZone` where every dimension of the slot ≥ the corresponding package dimension, the slot with the **smallest volume** (`widthMm × heightMm × depthMm`) is selected.

**Endpoint:** `POST /api/v1/packages/allocate`
**Status:** `201 Created`

**Request Body:**

| Field             | Type            | Required | Constraints |
|-------------------|-----------------|----------|-------------|
| `trackingNumber`  | String          | Yes      | Unique      |
| `recipientName`   | String          | Yes      |             |
| `widthMm`         | int             | Yes      | >= 1        |
| `heightMm`        | int             | Yes      | >= 1        |
| `depthMm`         | int             | Yes      | >= 1        |
| `temperatureZone` | TemperatureZone | Yes      |             |

**Request Example:**
```json
{
  "trackingNumber": "PKG-20241201-001",
  "recipientName": "Alice Smith",
  "widthMm": 180,
  "heightMm": 220,
  "depthMm": 300,
  "temperatureZone": "AMBIENT"
}
```

**Response Example:**
```json
{
  "trackingNumber": "PKG-20241201-001",
  "lockerName": "lobby-A",
  "column": 1,
  "row": 2,
  "pickupCode": "483921",
  "allocatedAt": "2024-12-01T09:30:00"
}
```

> **Note:** The `pickupCode` must be communicated to the recipient — this would typically trigger a notification (email/SMS) in a production system.

**Error Cases:**

| Condition                            | Status | Title                       |
|--------------------------------------|--------|-----------------------------|
| Tracking number already allocated    | 409    | Duplicate Tracking Number   |
| No compatible / fitting slot found   | 422    | No Available Slot           |
| Validation failure                   | 400    | Validation Failed           |

---

### 9. Release by Tracking Number

Marks the slot as AVAILABLE again and records the pickup timestamp. Used by building staff when a package is manually collected.

**Endpoint:** `POST /api/v1/packages/{trackingNumber}/release`
**Status:** `200 OK`

**Path Parameters:**

| Parameter        | Type   | Description              |
|------------------|--------|--------------------------|
| `trackingNumber` | String | Package tracking number  |

**Response Example:**
```json
{
  "trackingNumber": "PKG-20241201-001",
  "lockerName": "lobby-A",
  "column": 1,
  "row": 2,
  "pickedUpAt": "2024-12-01T14:22:10"
}
```

**Error Cases:**

| Condition                  | Status | Title               |
|----------------------------|--------|---------------------|
| Package not found          | 404    | Package Not Found   |
| Package already picked up  | 422    | Invalid Slot State  |

---

### 10. Find Package

Returns the current or historical location of a package by its tracking number.

**Endpoint:** `GET /api/v1/packages/{trackingNumber}`
**Status:** `200 OK`

**Path Parameters:**

| Parameter        | Type   | Description              |
|------------------|--------|--------------------------|
| `trackingNumber` | String | Package tracking number  |

**Response — Package currently in locker:**
```json
{
  "trackingNumber": "PKG-20241201-001",
  "recipientName": "Alice Smith",
  "lockerName": "lobby-A",
  "column": 1,
  "row": 2,
  "packageStatus": "STORED",
  "storedAt": "2024-12-01T09:30:00",
  "pickedUpAt": null
}
```

**Response — Package already picked up:**
```json
{
  "trackingNumber": "PKG-20241201-001",
  "recipientName": "Alice Smith",
  "lockerName": "lobby-A",
  "column": 1,
  "row": 2,
  "packageStatus": "PICKED_UP",
  "storedAt": "2024-12-01T09:30:00",
  "pickedUpAt": "2024-12-01T14:22:10"
}
```

**Error Cases:**

| Condition          | Status | Title              |
|--------------------|--------|--------------------|
| Package not found  | 404    | Package Not Found  |

---

## Complete Test Payloads

The following sequence exercises all API features end-to-end.

### Step 1: Register an AMBIENT locker (lobby-A) with 4 slots of varying sizes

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
  }'
```

### Step 2: Register a CHILLED locker (kitchen-B)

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
  }'
```

### Step 3: Register a FROZEN locker (storage-C)

```bash
curl -s -X POST http://localhost:8080/api/v1/lockers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "storage-C",
    "temperatureZone": "FROZEN",
    "slots": [
      {"column":1,"row":1,"widthMm":350,"heightMm":250,"depthMm":450}
    ]
  }'
```

### Step 4: List all lockers

```bash
curl -s http://localhost:8080/api/v1/lockers
```

### Step 5: Allocate slot — small ambient package (expects best-fit: col 2, row 2)

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-001",
    "recipientName": "Alice Smith",
    "widthMm": 90,
    "heightMm": 140,
    "depthMm": 190,
    "temperatureZone": "AMBIENT"
  }'
```

> Expected: Allocated to `lobby-A` at `column=2, row=2` (smallest slot that fits: 100×150×200 mm)

### Step 6: Allocate slot — medium ambient package

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-002",
    "recipientName": "Bob Jones",
    "widthMm": 180,
    "heightMm": 230,
    "depthMm": 320,
    "temperatureZone": "AMBIENT"
  }'
```

> Expected: Allocated to `lobby-A` at `column=1, row=2` (200×250×350 is next smallest that fits)

### Step 7: Allocate slot — chilled package (grocery)

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-003",
    "recipientName": "Carol White",
    "widthMm": 240,
    "heightMm": 190,
    "depthMm": 290,
    "temperatureZone": "CHILLED"
  }'
```

> Expected: Allocated to `kitchen-B` at `column=1, row=2`

### Step 8: Allocate slot — frozen package

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-004",
    "recipientName": "Dave Brown",
    "widthMm": 300,
    "heightMm": 200,
    "depthMm": 400,
    "temperatureZone": "FROZEN"
  }'
```

### Step 9: Try duplicate tracking number — expects 409

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-001",
    "recipientName": "Duplicate",
    "widthMm": 50,
    "heightMm": 50,
    "depthMm": 50,
    "temperatureZone": "AMBIENT"
  }'
```

### Step 10: Try oversized package — expects 422

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-HUGE",
    "recipientName": "Eve",
    "widthMm": 9999,
    "heightMm": 9999,
    "depthMm": 9999,
    "temperatureZone": "AMBIENT"
  }'
```

### Step 11: Get slot status (occupied)

```bash
curl -s http://localhost:8080/api/v1/lockers/lobby-A/slots/2/2
```

### Step 12: Find package by tracking number

```bash
curl -s http://localhost:8080/api/v1/packages/PKG-001
```

### Step 13: Get locker summary after allocations

```bash
curl -s http://localhost:8080/api/v1/lockers/lobby-A
```

### Step 14: Disable a slot

```bash
curl -s -X PATCH http://localhost:8080/api/v1/lockers/lobby-A/slots/2/1/disable
```

### Step 15: Try to allocate to a full locker zone — expects 422

```bash
# First allocate the remaining AMBIENT slots:
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-005",
    "recipientName": "Frank",
    "widthMm": 250,
    "heightMm": 350,
    "depthMm": 450,
    "temperatureZone": "AMBIENT"
  }'

# Now try to allocate when no AMBIENT slots remain:
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-006",
    "recipientName": "Grace",
    "widthMm": 100,
    "heightMm": 100,
    "depthMm": 100,
    "temperatureZone": "AMBIENT"
  }'
```

### Step 16: Release a package by tracking number

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/PKG-001/release
```

### Step 17: Verify slot is now available again

```bash
curl -s http://localhost:8080/api/v1/lockers/lobby-A/slots/2/2
```

### Step 18: Verify package shows as PICKED_UP

```bash
curl -s http://localhost:8080/api/v1/packages/PKG-001
```

### Step 19: Try to release again — expects 422

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/PKG-001/release
```

### Step 20: Release via pickup code (use the code from Step 7 response)

```bash
# Replace XXXXXX with the actual pickupCode from PKG-003 allocation response
curl -s -X POST http://localhost:8080/api/v1/lockers/kitchen-B/pickup \
  -H "Content-Type: application/json" \
  -d '{"pickupCode": "XXXXXX"}'
```

### Step 21: Try invalid pickup code — expects 400

```bash
curl -s -X POST http://localhost:8080/api/v1/lockers/lobby-A/pickup \
  -H "Content-Type: application/json" \
  -d '{"pickupCode": "000000"}'
```

### Step 22: Try malformed pickup code — expects 400 Validation Failed

```bash
curl -s -X POST http://localhost:8080/api/v1/lockers/lobby-A/pickup \
  -H "Content-Type: application/json" \
  -d '{"pickupCode": "12AB"}'
```

### Step 23: Enable the disabled slot

```bash
curl -s -X PATCH http://localhost:8080/api/v1/lockers/lobby-A/slots/2/1/enable
```

### Step 24: Try disabling an already-disabled slot — expects 422

```bash
curl -s -X PATCH http://localhost:8080/api/v1/lockers/lobby-A/slots/2/1/disable
curl -s -X PATCH http://localhost:8080/api/v1/lockers/lobby-A/slots/2/1/disable
```

### Step 25: Try duplicate locker name — expects 409

```bash
curl -s -X POST http://localhost:8080/api/v1/lockers \
  -H "Content-Type: application/json" \
  -d '{
    "name": "lobby-A",
    "temperatureZone": "FROZEN",
    "slots": [{"column":1,"row":1,"widthMm":100,"heightMm":100,"depthMm":100}]
  }'
```

### Step 26: Try non-existent locker — expects 404

```bash
curl -s http://localhost:8080/api/v1/lockers/does-not-exist
```

### Step 27: Try non-existent slot — expects 404

```bash
curl -s http://localhost:8080/api/v1/lockers/lobby-A/slots/99/99
```

### Step 28: Try non-existent package — expects 404

```bash
curl -s http://localhost:8080/api/v1/packages/GHOST-TRACKING-NUMBER
```

### Step 29: Validation — missing required fields — expects 400

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{}'
```

### Step 30: Validation — invalid dimension (zero) — expects 400

```bash
curl -s -X POST http://localhost:8080/api/v1/packages/allocate \
  -H "Content-Type: application/json" \
  -d '{
    "trackingNumber": "PKG-999",
    "recipientName": "Test",
    "widthMm": 0,
    "heightMm": 100,
    "depthMm": 100,
    "temperatureZone": "AMBIENT"
  }'
```

---

*Full interactive documentation available at `http://localhost:8080/swagger-ui.html` when the service is running.*
