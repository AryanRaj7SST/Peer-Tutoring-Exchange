# Peer Tutoring Exchange (Lab 02)

This is my Spring Boot Lab 02 project. It stores tutor profiles (`TutorProfile`) and tutoring offers (`TutoringOffer`) using Spring Data JPA, Bean Validation, and H2.

I only built Lab 02. There is no authentication, pagination, global error handler, slot system, or booking flow.

## Setup

Requirements:
- Java 21 or newer (the Maven target is Java 21; I compiled and tested with JDK 25).
- No global Maven install is needed because the project includes the Maven wrapper (`mvnw` and `mvnw.cmd`).

Start the app on Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS or Linux:

```bash
./mvnw spring-boot:run
```

The server listens on `http://localhost:8080`.

Run the tests:

```powershell
.\mvnw.cmd test
```

## Database

I use H2 in file mode so records survive restarts.

- Config file: `src/main/resources/application.properties`
- JDBC URL: `jdbc:h2:file:./data/peer-tutoring-exchange`
- Driver: `org.h2.Driver`
- Username: `sa`
- Password: (empty)
- Schema mode: `spring.jpa.hibernate.ddl-auto=update`
- `spring.jpa.open-in-view=false`

The database files live in `./data`, which is in `.gitignore`.

The H2 console is enabled at `http://localhost:8080/h2-console`. I started the app and confirmed `/h2-console` redirects to `/h2-console/` and returns HTTP `200`. Spring Boot 4 uses the `spring-boot-h2console` dependency, which is in `pom.xml`.

Stop the app with `Ctrl+C` so H2 flushes and closes the database file cleanly.

## Endpoints

### Tutor profiles (`/api/profiles`)

| Method | Path | Service / Controller method | Success status |
|---|---|---|---|
| `POST` | `/api/profiles` | `create` | `201` |
| `GET` | `/api/profiles` | `findAll` | `200` |
| `GET` | `/api/profiles/{id}` | `findById` | `200` |
| `PUT` | `/api/profiles/{id}` | `replace` | `200` |
| `PATCH` | `/api/profiles/{id}` | `patch` | `200` |
| `GET` | `/api/profiles/search?tag=...` | `searchByTag` | `200` |

### Tutoring offers (`/api/listings`)

| Method | Path | Service / Controller method | Success status |
|---|---|---|---|
| `POST` | `/api/listings` | `create` | `201` |
| `GET` | `/api/listings` | `findAll` | `200` |
| `GET` | `/api/listings/{id}` | `findById` | `200` |
| `PUT` | `/api/listings/{id}` | `replace` | `200` |
| `PATCH` | `/api/listings/{id}` | `patch` | `200` |
| `GET` | `/api/listings/search?tag=...` | `searchByTag` | `200` |
| `GET` | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | `200` |

Error status codes (using `ResponseStatusException` and default Spring Boot responses):
- `400`: invalid request body, blank string on PATCH, or missing `tag` parameter on `/search`.
- `404`: missing profile, missing listing, or unknown `ownerId` (including on `GET /api/listings/by-owner/{ownerId}`).
- `409`: contact email already used by another profile.

### Example requests

Create a profile (`201`):

```bash
curl -X POST http://localhost:8080/api/profiles \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Asha Rao",
    "email": "asha@example.test",
    "bio": "Teaches Java to beginners",
    "subjectTags": ["java"]
  }'
```

Response:

```json
{
  "id": 1,
  "name": "Asha Rao",
  "email": "asha@example.test",
  "bio": "Teaches Java to beginners",
  "subjectTags": ["java"]
}
```

Create a listing (`201`):

```bash
curl -X POST http://localhost:8080/api/listings \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Java collections practice",
    "description": "Beginner exercises on lists and maps",
    "topicTags": ["collections"],
    "ownerId": 1
  }'
```

Response:

```json
{
  "id": 1,
  "title": "Java collections practice",
  "description": "Beginner exercises on lists and maps",
  "topicTags": ["collections"],
  "ownerId": 1
}
```

Patch one field (`200`):

```bash
curl -X PATCH http://localhost:8080/api/listings/1 \
  -H "Content-Type: application/json" \
  -d '{
    "title": "Java collections lab prep",
    "description": null
  }'
```

Search by tag and list by owner (`200`):

```bash
curl "http://localhost:8080/api/profiles/search?tag=JAVA"
curl "http://localhost:8080/api/listings/search?tag=CoLLeCtIoNs"
curl "http://localhost:8080/api/listings/by-owner/1"
```

I also saved a Postman collection in `postman_collection.json`.

## DTO and mapping decisions

- I used plain Java `record` types in `edu.sst.peertutoringexchange.dto`: `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` for both `TutorProfile` and `TutoringOffer`.
- I wrote mapping code by hand in the services. Entities stay out of the controllers.
- Tag sets use `Set<String>` (`LinkedHashSet` inside the entities) and are copied into a new `LinkedHashSet` when building responses.
- Services trim text fields and trim and lowercase emails and tags (`Locale.ROOT`) before saving.
- `bio` and `description` allow up to `1000` characters in both the entities and the DTOs. Each tag element has `@NotBlank @Size(max = 255)`.
- **Explicit `null` on `PATCH`:** I chose to treat explicit `null` the same as an omitted field. The existing value is kept unchanged. Optional string fields on `PATCH` use `@Pattern(regexp = "(?s).*\\S.*", message = "must not be blank")` so `null` is allowed while `""` and whitespace-only strings return `400`.
- **`ownerId` on `PUT` and `PATCH`:** Both `TutoringOfferReplaceRequest` and `TutoringOfferPatchRequest` include `ownerId`. When provided, the service checks that the target profile exists and returns `404` if it does not.
- A profile can keep its own email on `PUT` and `PATCH`. Using another profile's email returns `409`.
- The relationship field on `TutoringOffer` is named `owner`.

## Verification results

Automated tests (`.\mvnw.cmd test`):
- `PeerTutoringExchangeApplicationTests`: 1 passed.
- `RepositoryTests` (`@DataJpaTest`): 5 passed (email ignore-case lookup, duplicate email rejection, profile tag search, offer tag search, owner lookup).
- `ServiceTests` (`@SpringBootTest` + `@Transactional`): 4 passed.
- `ControllerTests` (`@SpringBootTest` + `@AutoConfigureMockMvc` + `@Transactional`): 2 passed.
- Total: `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`.

Live HTTP checks against `http://localhost:8080`:

| Check | Request | Expected | Actual |
|---|---|---|---|
| Create Asha profile | `POST /api/profiles` | `201` | `201` (`id=1`, `email="asha@example.test"`, `subjectTags=["java"]`) |
| Create Rohan profile | `POST /api/profiles` | `201` | `201` (`id=2`, `email="rohan@example.test"`, `subjectTags=["sql"]`) |
| Duplicate email on create | `POST /api/profiles` (`ASHA@example.test`) | `409` | `409` |
| Invalid profile create | `POST /api/profiles` (blank name, bad email) | `400` | `400` |
| List all profiles | `GET /api/profiles` | `200`, array of DTOs | `200`, 2 profiles |
| Get Asha profile | `GET /api/profiles/1` | `200`, DTO | `200` |
| Get missing profile | `GET /api/profiles/9999` | `404` | `404` |
| Search profiles (mixed case) | `GET /api/profiles/search?tag=JAVA` | `200`, Asha | `200`, 1 match |
| Search profiles (no match) | `GET /api/profiles/search?tag=python` | `200`, `[]` | `200`, `[]` |
| Search profiles (no `tag`) | `GET /api/profiles/search` | `400` | `400` |
| Replace Asha profile | `PUT /api/profiles/1` (keeps `ASHA@example.test`) | `200` | `200`, updated bio and tags |
| Patch Asha (`bio` + `name: null`) | `PATCH /api/profiles/1` | `200`, `name` and tags unchanged | `200`, `name="Asha Rao"`, new `bio`, tags kept |
| Patch Asha (blank `bio`) | `PATCH /api/profiles/1` (`"   "`) | `400` | `400` |
| Patch Rohan (Asha's email) | `PATCH /api/profiles/2` | `409` | `409` |
| Create Asha listing | `POST /api/listings` | `201` | `201` (`id=1`, `ownerId=1`, `topicTags=["collections"]`) |
| Create listing (unknown owner) | `POST /api/listings` (`ownerId=9999`) | `404` | `404` |
| Create invalid listing | `POST /api/listings` (blank title) | `400` | `400` |
| List all listings | `GET /api/listings` | `200`, array of DTOs | `200`, 1 listing |
| Get listing by ID | `GET /api/listings/1` | `200`, DTO | `200` |
| Get missing listing | `GET /api/listings/9999` | `404` | `404` |
| Search listings (mixed case) | `GET /api/listings/search?tag=CoLLeCtIoNs` | `200`, listing 1 | `200`, 1 match |
| Search listings (no match) | `GET /api/listings/search?tag=streams` | `200`, `[]` | `200`, `[]` |
| Search listings (no `tag`) | `GET /api/listings/search` | `400` | `400` |
| Listings by Asha | `GET /api/listings/by-owner/1` | `200`, listing 1 | `200`, 1 match |
| Listings by Rohan (0 offers) | `GET /api/listings/by-owner/2` | `200`, `[]` | `200`, `[]` |
| Listings by unknown owner | `GET /api/listings/by-owner/9999` | `404` | `404` |
| Replace listing | `PUT /api/listings/1` | `200` | `200`, updated title, description, tags |
| Patch listing (`title` + `description: null`) | `PATCH /api/listings/1` | `200`, `description`, tags, `ownerId` unchanged | `200`, new `title`, rest kept |
| Patch listing (blank `title`) | `PATCH /api/listings/1` (`"   "`) | `400` | `400` |

### Restart persistence

- In an earlier scripted restart run, the process was stopped forcefully (`taskkill /F` / `Stop-Process -Force`) right after updating listing 1. After restart, the patched profile survived, while listing 1 reverted to its original created values (`"Java collections practice"`).
- I then ran the restart check manually: I patched listing 1, confirmed the new title with `GET /api/listings/1`, stopped the app gracefully with `Ctrl+C`, started it again, and confirmed with `GET` that the new title was still there.
