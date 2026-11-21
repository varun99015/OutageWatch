# API Reference

All endpoints are served behind the API gateway at `http://localhost:8080`.
Unless marked **public**, an `Authorization: Bearer <jwt>` header is required.

## Contents

- [Auth](#auth)
- [Subscribers](#subscribers)
- [Reports](#reports)
- [Outages](#outages)

## Auth

### `POST /auth/register`

**Public.** Register a new subscriber (user + default area).

Request:

```json
{
  "email": "resident@example.com",
  "password": "secret123",
  "area": "Koramangala"
}
```

Response `201 Created`:

```json
{
  "id": "3f2b8b3e-1c2a-4f5e-9d8a-7b6c5a4d3e2f",
  "email": "resident@example.com",
  "area": "Koramangala"
}
```

Errors: `400` (validation / email already exists), `409` maybe not used.

### `POST /auth/login`

**Public.** Authenticate and receive a JWT.

Request:

```json
{
  "email": "resident@example.com",
  "password": "secret123"
}
```

Response `200 OK`:

```json
{
  "token": "<jwt>",
  "type": "Bearer",
  "expiresIn": 86400,
  "userId": "3f2b8b3e-1c2a-4f5e-9d8a-7b6c5a4d3e2f"
}
```

Error: `401` for bad credentials.

## Subscribers

### `GET /subscribers/{id}`

**Auth:** JWT.

Response `200 OK`:

```json
{
  "id": "3f2b8b3e-1c2a-4f5e-9d8a-7b6c5a4d3e2f",
  "email": "resident@example.com",
  "area": "Koramangala"
}
```

Error: `404` unknown subscriber.

## Reports

### `POST /reports`

**Auth:** JWT.

Request:

```json
{
  "reporterId": "3f2b8b3e-1c2a-4f5e-9d8a-7b6c5a4d3e2f",
  "type": "POWER",
  "area": "Koramangala",
  "timestamp": "2026-11-21T10:00:00Z"
}
```

- `type`: `POWER` | `WATER` | `INTERNET`
- `timestamp`: ISO-8601 instant; defaults to now if null.

Response `201 Created`:

```json
{
  "id": "8a9b8c8d-7e6f-4a3b-2c1d-0e9f8a7b6c5d",
  "reporterId": "3f2b8b3e-1c2a-4f5e-9d8a-7b6c5a4d3e2f",
  "type": "POWER",
  "area": "Koramangala",
  "timestamp": "2026-11-21T10:00:00Z",
  "verified": true
}
```

`verified` reflects whether the reporter was found via subscriber-service.

Errors: `400` validation, `401` no token, `403` not allowed, `404` unknown reporter
or area missing.

### `GET /reports`

**Auth:** JWT.

Query params: `?area=`, `?type=`, `?limit=`, `?offset=`.

Response: `200 OK` — list of reports.

## Outages

### `GET /outages/active`

**Auth:** JWT.

Query params: `?area=` (optional filter).

Response `200 OK`:

```json
[
  {
    "id": "d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f90",
    "area": "Koramangala",
    "type": "POWER",
    "status": "ACTIVE",
    "confirmedAt": "2026-11-21T10:03:12Z",
    "resolvedAt": null,
    "contributingReports": 5
  }
]
```

### `GET /outages/{id}`

**Auth:** JWT.

Response `200 OK`:

```json
{
  "id": "d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f90",
  "area": "Koramangala",
  "type": "POWER",
  "status": "ACTIVE",
  "confirmedAt": "2026-11-21T10:03:12Z",
  "resolvedAt": null,
  "contributingReports": 5
}
```

Errors: `404` not found.
