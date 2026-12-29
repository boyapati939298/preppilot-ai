# PrepPilot AI — API Reference

Base URL (local dev): `http://localhost:8080`

All error responses use a consistent JSON format:

```json
{
  "timestamp": "2026-12-29T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/auth/register",
  "details": {
    "email": "must be a well-formed email address"
  }
}
```

## Public Endpoints

### `GET /api/health`
Returns service status.

**Response `200 OK`:**
```json
{
  "status": "UP",
  "service": "preppilot-ai-backend",
  "timestamp": "2026-12-29T10:00:00Z"
}
```

### `POST /api/auth/register`
Creates a new `STUDENT` account and returns a JWT.

**Request body:**
```json
{
  "fullName": "Asha Rao",
  "email": "asha@example.com",
  "password": "StrongPassword123!"
}
```

**Validation:**
- `fullName`: required, 2–80 characters
- `email`: required, valid email format, normalized to lowercase
- `password`: required, 8–72 characters

**Response `201 Created`:**
```json
{
  "token": "<jwt>",
  "tokenType": "Bearer",
  "expiresInMs": 86400000,
  "user": {
    "id": "...",
    "fullName": "Asha Rao",
    "email": "asha@example.com",
    "role": "STUDENT",
    "createdAt": "2026-12-29T10:00:00Z"
  }
}
```

**Errors:** `400 Bad Request` (validation), `409 Conflict` (email already registered).

### `POST /api/auth/login`
Authenticates an existing user and returns a JWT.

**Request body:**
```json
{
  "email": "asha@example.com",
  "password": "StrongPassword123!"
}
```

**Response `200 OK`:** Same payload shape as `POST /api/auth/register`.

**Errors:** `400 Bad Request` (validation), `401 Unauthorized` (invalid credentials).

## Authenticated Endpoints

Include `Authorization: Bearer <jwt>`.

### `GET /api/auth/me`
Returns the profile summary for the currently authenticated user.

**Response `200 OK`:**
```json
{
  "id": "...",
  "fullName": "Asha Rao",
  "email": "asha@example.com",
  "role": "STUDENT",
  "createdAt": "2026-12-29T10:00:00Z"
}
```

**Errors:** `401 Unauthorized` (missing, invalid, or expired token).

## Admin Endpoints (`ROLE_ADMIN`)

### `GET /api/admin/overview`
Returns basic platform stats for the admin dashboard.

**Response `200 OK`:**
```json
{
  "totalUsers": 12,
  "studentCount": 11,
  "adminCount": 1
}
```

**Errors:** `401 Unauthorized`, `403 Forbidden` (authenticated without `ADMIN` role).
