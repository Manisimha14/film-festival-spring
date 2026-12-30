# Film Festival Submission Portal

Spring Boot REST API for managing filmmaker profiles and the film entries they own.

- **Application:** Film Festival Submission Portal
- **Base package:** `edu.sst.filmfestivalsubmissionportal`
- **Current entry point:** `FilmFestivalSubmissionPortalApplication`
- **Stack:** Java 25, Spring Boot 4.2.1, Spring MVC, Spring Data JPA, Hibernate, H2 (default), PostgreSQL (optional)

---

## Setup & Running

### Prerequisites

- JDK 25
- Maven Wrapper (included)

### Default database: file-based H2

The application uses a local H2 relational database by default. Records are stored under `data/film-festival` and are retained across application restarts.

Relevant settings from `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/film-festival;AUTO_SERVER=TRUE
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
```

### Optional PostgreSQL database

Create a database:

```sql
CREATE DATABASE film_festival;
```

Then update the datasource settings in `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/film_festival
spring.datasource.username=postgres
spring.datasource.password=<your-password>
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

Do not commit real database credentials. The PostgreSQL driver is included in the Maven dependencies.

### Build, test, and run

From the project directory:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The API listens at `http://localhost:8080`.

---

## Architecture & Packages

| Package | Classes |
|---|---|
| `edu.sst.filmfestivalsubmissionportal` | `FilmFestivalSubmissionPortalApplication` |
| `edu.sst.filmfestivalsubmissionportal.entity` | `FilmmakerProfile`, `FilmEntry` |
| `edu.sst.filmfestivalsubmissionportal.repository` | `FilmmakerProfileRepository`, `FilmEntryRepository` |
| `edu.sst.filmfestivalsubmissionportal.dto` | Profile and entry create, replace, patch, and response DTOs |
| `edu.sst.filmfestivalsubmissionportal.service` | `FilmmakerProfileService`, `FilmEntryService` |
| `edu.sst.filmfestivalsubmissionportal.controller` | `FilmmakerProfileController`, `FilmEntryController` |

### Entities & JPA relationship

- **`FilmmakerProfile`** (`filmmaker_profiles`): generated `id`, `name`, unique non-null `email`, `bio`, and tags stored in `filmmaker_profile_tags`.
- **`FilmEntry`** (`film_entries`): generated `id`, `title`, `synopsis`, tags stored in `film_entry_tags`, and a required `owner` relationship using `@ManyToOne` and the `owner_id` foreign key.
- Multiple entries may reference one profile. The service verifies the owner exists before creating or moving an entry, and before returning entries by owner.

### Repository methods

- **`FilmmakerProfileRepository`**
  - `findByEmailIgnoreCase(String email)` checks for a matching contact email without regard to case.
  - `findDistinctByTag(String tag, Pageable pageable)` returns a distinct paginated tag match.
- **`FilmEntryRepository`**
  - `findDistinctByTag(String tag, Pageable pageable)` returns a distinct paginated tag match.
  - `findByOwner_Id(Long ownerId, Pageable pageable)` returns paginated entries for the specified profile.

---

## DTO Design & Update Semantics

Request and response DTOs live in `edu.sst.filmfestivalsubmissionportal.dto`. Controllers accept request DTOs and return response DTOs; JPA entities are not returned from the API.

| Operation | `FilmmakerProfile` fields | `FilmEntry` fields |
|---|---|---|
| `CreateRequest` | `name`, `email`, `bio`, `tags` | `title`, `synopsis`, `tags`, `ownerId` |
| `ReplaceRequest` | `name`, `email`, `bio`, `tags` | `title`, `synopsis`, `tags`, `ownerId` |
| `PatchRequest` | `name`, `email`, `bio`, `tags` | `title`, `synopsis`, `tags`, `ownerId` |
| `Response` | `id`, `name`, `email`, `bio`, `tags` | `id`, `title`, `synopsis`, `tags`, `ownerId` |

### Key decisions

- Request DTOs do not contain generated IDs. Updates load the entity addressed by the route ID and preserve its ID.
- Emails are trimmed and checked case-insensitively by the service; a conflicting email returns `409 Conflict`.
- Tags are trimmed, blank tag values are rejected, and tags are stored as sets. Searches match an entire tag, without regard to case.
- **PUT (`replace`)** requires the full editable state and replaces it.
- **PATCH (`patch`)** changes only supplied fields. Omitted values remain unchanged. Explicit JSON `null` for required details is rejected.
- Blank required values return `400 Bad Request`. An unknown profile or listing returns `404 Not Found`; an unknown owner also returns `404 Not Found`.

---

## Endpoints

### Filmmaker profiles (`/api/profiles`)

| HTTP | Path | Controller method | Success |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201 Created` |
| `GET` | `/api/profiles` | `findAll` | `200 OK` |
| `GET` | `/api/profiles/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200 OK` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200 OK` |

### Film entries (`/api/listings`)

| HTTP | Path | Controller method | Success |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201 Created` |
| `GET` | `/api/listings` | `findAll` | `200 OK` |
| `GET` | `/api/listings/{id}` | `findById` | `200 OK` |
| `PUT` | `/api/listings/{id}` | `replace` | `200 OK` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200 OK` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200 OK` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200 OK` |

### Status codes

- `201` for successful creates.
- `200` for successful reads and updates. Collection routes return page response DTOs, including empty `content` when appropriate.
- `400` for invalid input, including blank required values or a blank search tag.
- `404` for a missing profile, listing, or owner.
- `409` for a conflicting contact email.

---

## Sample Walkthrough (`curl`)

The sample uses filmmaker Satyajit Ray and his film *Pather Panchali*. The `.test` email is a reserved example address, not a real contact. Use the actual generated profile ID returned by the first request as `ownerId` and in subsequent URLs; the example `1` is only a placeholder.

```bash
# 1. Create a filmmaker profile
curl -i -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Satyajit Ray",
    "email": "satyajit.ray@example.test",
    "bio": "Indian filmmaker and screenwriter",
    "tags": ["Bengali cinema", "drama"]
  }'

# 2. Create a film entry with the profile ID from step 1
curl -i -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Pather Panchali",
    "synopsis": "Apu and his sister Durga grow up in rural Bengal amid hardship and change.",
    "tags": ["Bengali cinema", "feature-film"],
    "ownerId": 1
  }'

# 3. Search using mixed-case tags
curl "http://localhost:8080/api/profiles/search?tag=DRAMA"
curl "http://localhost:8080/api/listings/search?tag=FEATURE-FILM"

# 4. Retrieve entries through their owner profile (replace 1 with the generated ID)
curl http://localhost:8080/api/listings/by-owner/1

# 5. Patch one field
curl -i -X PATCH http://localhost:8080/api/profiles/1 \
  -H "Content-Type: application/json" \
  -d '{ "bio": "Indian filmmaker and screenwriter" }'
```

---

## Postman Collection

Import [`postman_collection.json`](./postman_collection.json) into Postman. It contains **8 requests** for:

1. Creating a profile and verifying its generated ID and response DTO.
2. Listing profiles and searching with a mixed-case tag.
3. Patching the profile bio while checking that other fields remain unchanged.
4. Creating a listing under the generated profile ID.
5. Searching listings and listing them by owner.
6. Confirming an unknown owner returns a JSON `404` response.

The collection captures generated IDs and generates a unique email for each run, so it can be rerun against the persistent H2 database.

Run the collection with Newman while the application is running:

```powershell
npx.cmd --yes newman run .\postman_collection.json --reporters cli
```

---

## Verification Results

Verified on **2026-12-30**:

- **Maven tests:** 9 tests passed, 0 failures, 0 errors, 0 skipped.
- **Postman/Newman:** 13 requests passed, 13 assertions passed, 0 failed.
- The suite includes profile CRUD and duplicate-email flows, listing CRUD and owner flows, pagination and tag search, validation and malformed JSON, missing/invalid resources, framework 405/415 responses, and a simulated unexpected-exception `500` response.
- Live startup was verified on port `8080`; runtime probes confirmed paginated JSON responses, validation `400`, missing-owner `404`, and listing/profile creation.
- If Docker is not available, so the test infrastructure uses the existing file-based H2 database. Node.js is available, but the application is REST API-only, so browser E2E is not applicable.

---


