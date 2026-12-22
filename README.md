# Peer Tutoring Exchange (Spring Boot Lab 02)

REST API for managing tutor profiles and tutoring offers using Spring Boot, Spring Data JPA, DTOs, and a persistent relational database.

- **Application name:** `Peer Tutoring Exchange`
- **Base package:** `edu.sst.peertutoringexchange`
- **Entry point:** `edu.sst.peertutoringexchange.PeerTutoringExchangeApplication`

---

## Setup & Database

### Prerequisites
- Java 17+
- Maven 3.8+

### Database Configuration
This project uses a **file-based H2 relational database** so all records survive application restarts with zero external setup:

- **JDBC URL:** `jdbc:h2:file:./data/peertutoring;DB_CLOSE_DELAY=-1`
- **Username:** `sa`
- **Password:** *(empty)*
- **H2 Console:** `http://localhost:8080/h2-console`
- **Schema strategy:** `spring.jpa.hibernate.ddl-auto=update`

Data files are stored under `./data/` (ignored by `.gitignore`).

### Run the Application
```bash
mvn spring-boot:run
```

### Run the Tests
```bash
mvn test
```

---

## API Endpoints

### Tutor Profiles (`/api/profiles`)

| Method | Path | Controller Method | Success Status | Description |
|---|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201 Created` | Create a new tutor profile |
| `GET` | `/api/profiles` | `findAll` | `200 OK` | List all tutor profiles |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` | Get a tutor profile by ID |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` | Replace full editable state |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` | Partially update supplied fields |
| `GET` | `/api/profiles/search?tag={tag}` | `searchByTag` | `200 OK` | Case-insensitive exact tag search |

### Tutoring Offers (`/api/listings`)

| Method | Path | Controller Method | Success Status | Description |
|---|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201 Created` | Create a tutoring offer for an existing tutor |
| `GET` | `/api/listings` | `findAll` | `200 OK` | List all tutoring offers |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` | Get a tutoring offer by ID |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` | Replace full editable state |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` | Partially update supplied fields |
| `GET` | `/api/listings/search?tag={tag}` | `searchByTag` | `200 OK` | Case-insensitive exact tag search |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` | List offers for an existing tutor (`404` if owner does not exist) |

### Error Status Codes
- `400 Bad Request` — Invalid input (missing/blank required fields, invalid email, blank tag search parameter, blank non-null patch field)
- `404 Not Found` — Missing profile, missing listing, or unknown `ownerId`
- `409 Conflict` — Duplicate contact email (checked case-insensitively)

---

## Sample Walkthrough (curl)

```bash
# 1. Create Asha Rao
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Asha Rao",
    "email": "asha@example.test",
    "bio": "Teaches Java to beginners",
    "tags": ["java"]
  }'

# 2. Create a tutoring offer under Asha Rao (assuming id=1)
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Java collections practice",
    "description": "Beginner exercises on lists and maps",
    "tags": ["collections"],
    "ownerId": 1
  }'

# 3. Search by tag (case-insensitive)
curl "http://localhost:8080/api/profiles/search?tag=JaVa"
curl "http://localhost:8080/api/listings/search?tag=COLLECTIONS"

# 4. Retrieve listings by owner
curl http://localhost:8080/api/listings/by-owner/1

# 5. Patch bio only (explicit null preserves existing name)
curl -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{
    "name": null,
    "bio": "Teaches Java, OOP, and Collections"
  }'
```

---

## DTO Decisions & Explicit Null Handling

Separate DTOs are used in `edu.sst.peertutoringexchange.dto` so JPA entities never leak into the API layer:

- `TutorProfileCreateRequest`, `TutorProfileReplaceRequest`, `TutorProfilePatchRequest`, `TutorProfileResponse`
- `TutoringOfferCreateRequest`, `TutoringOfferReplaceRequest`, `TutoringOfferPatchRequest`, `TutoringOfferResponse`

Key design rules:
- **Generated IDs** are never accepted from request DTOs and are preserved on `PUT` and `PATCH`.
- **`PUT` (Replace)** requires the full editable state (`@NotBlank`, `@Email`, `@NotEmpty`, `@NotNull`).
- **`PATCH` (Partial Update)** treats **both omitted fields and explicit `null` values** as "do not modify — preserve the existing stored value". If a field is supplied with a non-null value, it is validated (e.g., blank strings or invalid emails return `400 Bad Request`).
- **Tags** are trimmed and lowercased on write; JPQL queries use `DISTINCT` and `LOWER(t) = LOWER(:tag)` with bound parameters for case-insensitive exact matching without duplicate rows.
- **Email uniqueness** is enforced both at the database column level (`unique = true`) and via `findByEmailIgnoreCase` in the service layer to return `409 Conflict`.
- **Owner existence** is checked via `tutorProfileRepository.findById(ownerId)` before creating, updating, or listing offers by owner, returning `404 Not Found` if the tutor does not exist.

---

## Postman Collection & Verification Checklist

Import `postman/Peer-Tutoring-Exchange-Lab02.postman_collection.json` into Postman to run all requests against `http://localhost:8080`.

Checklist:
- [x] Create, list, get by ID, replace (`PUT`), patch (`PATCH`), and tag search for both modules
- [x] Mixed-case tag search returns matching records once (`DISTINCT`)
- [x] No-match search and empty list return `200 OK` with `[]`
- [x] `PATCH` with one field or explicit `null` preserves all other fields
- [x] Duplicate email returns `409 Conflict`
- [x] Invalid input returns `400 Bad Request`
- [x] Missing record or unknown owner returns `404 Not Found`
- [x] Valid owner with no offers returns `200 OK` with `[]`
- [x] Persistent file-based H2 database preserves records across restarts
