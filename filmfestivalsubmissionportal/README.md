# Film Festival Submission Portal

A Spring Boot REST API for filmmaker profiles and the film entries they manage. Profiles and entries are persisted with Spring Data JPA; each entry has a required owner profile.

## Features

- Create, list, retrieve, replace, patch, and search filmmaker profiles.
- Create, list, retrieve, replace, patch, and search film entries.
- Find entries by owner profile.
- Search complete tag values case-insensitively.
- Return DTOs from the API rather than exposing JPA entities.

## Requirements

- Java 25
- Maven Wrapper (included)
- H2 by default; PostgreSQL is supported as an alternative

## Run locally

From the project directory:

```powershell
.\mvnw.cmd spring-boot:run
```

The default database is file-backed H2 at `data/film-festival`. The database directory is ignored by Git, and data remains available after application restarts.

### Use PostgreSQL instead

Create a database:

```sql
CREATE DATABASE film_festival;
```

Set the datasource properties in `src/main/resources/application.properties` to your local PostgreSQL connection:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/film_festival
spring.datasource.username=postgres
spring.datasource.password=<your-password>
spring.datasource.driver-class-name=org.postgresql.Driver
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.PostgreSQLDialect
```

Do not commit real database credentials.

## API

All endpoints are served from `http://localhost:8080`.

### Filmmaker profiles

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/profiles` | Create a profile |
| GET | `/api/profiles` | List profiles |
| GET | `/api/profiles/{id}` | Get one profile |
| PUT | `/api/profiles/{id}` | Replace all editable profile fields |
| PATCH | `/api/profiles/{id}` | Update supplied profile fields |
| GET | `/api/profiles/search?tag=drama` | Find profiles by complete tag |

Example profile request:

```json
{
  "name": "Satyajit Ray",
  "email": "satyajit.ray@example.test",
  "bio": "Indian filmmaker and screenwriter",
  "tags": ["Bengali cinema", "drama"]
}
```

The name and film below refer to real cinema history; the `.test` email address is a reserved example address, not a real contact.

### Film entries

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/listings` | Create a listing |
| GET | `/api/listings` | List listings |
| GET | `/api/listings/{id}` | Get one listing |
| PUT | `/api/listings/{id}` | Replace all editable listing fields |
| PATCH | `/api/listings/{id}` | Update supplied listing fields |
| GET | `/api/listings/search?tag=feature-film` | Find listings by complete tag |
| GET | `/api/listings/by-owner/{ownerId}` | List entries for an existing profile |

Example listing request (use the profile's generated `id` as `ownerId`):

```json
{
  "title": "Pather Panchali",
  "synopsis": "Apu and his sister Durga grow up in rural Bengal amid hardship and change.",
  "tags": ["Bengali cinema", "feature-film"],
  "ownerId": 1
}
```

Replace `1` with the ID returned by `POST /api/profiles`; generated IDs are not fixed.

### Responses and errors

- Create requests return `201 Created`.
- Successful reads and updates return `200 OK`.
- Invalid or missing required input returns `400 Bad Request`.
- A missing profile, listing, or owner returns `404 Not Found`.
- A duplicate profile email returns `409 Conflict`.
- Lists and searches with no matches return an empty JSON array (`[]`).

## DTO and update behavior

- Create and replace requests use separate DTOs and provide the complete editable state.
- Response DTOs contain profile fields (`id`, `name`, `email`, `bio`, `tags`) or listing fields (`id`, `title`, `synopsis`, `tags`, `ownerId`).
- `PUT` replaces every editable field.
- `PATCH` changes only fields present in the JSON object. A field explicitly set to JSON `null` is treated as not supplied and remains unchanged.
- Tags are stored as sets. Tag searches match a whole tag without regard to case.
- Profile email uniqueness checks ignore case.

## Verification

Run the automated tests:

```powershell
.\mvnw.cmd test
```

Verified result: **PASS** — 4 tests, 0 failures, 0 errors, and 0 skipped.

Run the Postman collection against a running application with Newman:

```powershell
npx.cmd --yes newman run .\postman_collection.json --reporters cli
```

Verified result: **PASS** — all 8 requests and 11 assertions passed against the local API.

The collection captures generated profile and listing IDs from create responses, so it can be rerun against the persistent database. Its sample data is independent of the real-cinema examples in this README.

The collection covers these request flows:

1. Create a profile and verify the `201` response and returned DTO.
2. List profiles and search by a mixed-case tag.
3. Patch the profile bio and confirm other profile fields remain intact.
4. Create a listing using the generated profile ID.
5. Search listings by a mixed-case tag and list entries by owner.
6. Request listings for an unknown owner and verify the `404` JSON response.
.
