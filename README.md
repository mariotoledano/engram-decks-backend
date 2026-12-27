**English** | [Español](README.es.md)

# Engram Decks API

REST API for decks and flashcards. Java 21, Spring Boot 4.1, and MongoDB.

There are no user accounts and no password. Anyone who can reach port 8080 can read, change, and delete every deck. It is meant for a phone on the same Wi-Fi. Do not open that port on the router.

## Requirements

- JDK 21
- MongoDB listening on `localhost:27017`

The connection string is in `src/main/resources/application.properties`:

```properties
spring.mongodb.uri=mongodb://localhost:27017/engram-decks
```

It has no username and no password. Keep MongoDB bound to localhost. If you make it listen on every interface, the database is open on the network.

## Startup

Windows:

```bat
dev-utils\init-api.bat
```

Or with Maven:

```bat
mvnw.cmd spring-boot:run
```

Unix:

```sh
./mvnw spring-boot:run
```

The API listens on port 8080, on every interface of the computer. On startup it prints a block like this:

```text
Health:  http://localhost:8080/actuator/health
Swagger: http://localhost:8080/swagger-ui.html
In engram-decks-mobile use path:
 http://192.168.x.x:8080
```

That IP is the one to paste into the app (Settings, Server, Connect). `localhost` on the phone is the phone itself.

On Windows the firewall usually blocks inbound traffic to 8080 the first time. Allow Java on private networks. The phone and the computer have to be on the same Wi-Fi. Some guest networks isolate devices from each other: same network, and the phone still cannot reach the PC.

## Home network

- Do not forward port 8080 on the router, and do not publish the API on the Internet.
- Traffic is plain HTTP, with no encryption. On a trusted Wi-Fi that is enough for this trial.
- Swagger (`/swagger-ui.html`) and the OpenAPI JSON (`/v3/api-docs`) describe every route. They are meant for whoever has the server in front of them.
- Actuator exposes only `/actuator/health`, with no component details.
- Bulk delete is off (`engram.maintenance.enabled=false`). To turn it on on a trusted computer, set the property to `true` and restart. Each delete requires the body `{ "confirm": "BORRAR" }`. That word is not a credential: it shows up in the documentation as soon as the route exists.
- A browser on the local network can call `/api/**` and `/actuator/health` from `localhost`, `127.0.0.1`, `192.168.*`, `10.*`, and `172.16.*`–`172.31.*` (the iPhone hotspot range). The native app does not use CORS. `https` origins and public addresses are not accepted.

## Sample data

The script deletes the tags, decks, and cards in `engram-decks` and loads sample ones. MongoDB has to be running.

```bat
mongosh "mongodb://localhost:27017/engram-decks" --file dev-utils\mongo\seed-dev.mongodb.js
```

## Check

- Health: http://localhost:8080/actuator/health (`{"status":"UP"}`)
- Swagger: http://localhost:8080/swagger-ui.html
- Live contract: http://localhost:8080/v3/api-docs
- Prefix: `/api/v1`

| Method | Path |
| --- | --- |
| `GET`, `POST` | `/api/v1/decks` |
| `GET`, `PUT`, `PATCH`, `DELETE` | `/api/v1/decks/{id}` |
| `GET`, `POST` | `/api/v1/decks/{deckId}/flashcards` |
| `PUT` | `/api/v1/decks/{deckId}/flashcards/order` |
| `PUT` | `/api/v1/decks/{deckId}/flashcards/{flashcardId}/position` |
| `PUT` | `/api/v1/decks/{deckId}/flashcards/{flashcardId}` |
| `DELETE` | `/api/v1/decks/{deckId}/flashcards/{flashcardId}` |
| `GET` | `/api/v1/flashcards/unlinked` |
| `GET`, `POST` | `/api/v1/flashcards` |
| `GET`, `PUT`, `PATCH`, `DELETE` | `/api/v1/flashcards/{id}` |
| `GET`, `POST` | `/api/v1/tags` |
| `GET`, `PUT`, `DELETE` | `/api/v1/tags/{id}` |
| `GET` | `/api/v1/library` |
| `POST` | `/api/v1/study-sessions/preview` |
| `POST` | `/api/v1/study-sessions` |
| `GET` | `/api/v1/maintenance/summary` |
| `GET` | `/api/v1/maintenance/flashcards` |
| `DELETE` | `/api/v1/maintenance/decks` |
| `DELETE` | `/api/v1/maintenance/flashcards` |
| `DELETE` | `/api/v1/maintenance/unlinked` |

`GET /api/v1/library` returns every tag, deck, and card in a downloadable JSON file (`tags` at root, `tagIds` on decks and flashcards). Deleting a tag unlinks it from decks and flashcards without deleting them. Deleting a deck removes that id from the cards; a card that is still in another deck is not deleted. `POST /api/v1/decks/{deckId}/flashcards` links the card only to the id in the path and ignores `deckIds` in the body. `PUT .../flashcards/{flashcardId}` links a card that already exists. A study-session preview does not create a deck. Saving it creates a deck and links existing cards. The maintenance routes exist only when `engram.maintenance.enabled=true`. While they are off, calling them returns 500 with the generic message, the same as a route that does not exist. That response does not include the configuration or the database contents.

## Utilities

| File | What it is for |
| --- | --- |
| `dev-utils/init-api.bat` | Starts the API. Checks Java and that something is listening on port 27017 |
| `dev-utils/mongo/seed-dev.mongodb.js` | Deletes and reloads sample tags, decks, and cards |
| `dev-utils/api-docs-json/download-api-docs.bat` | Saves the OpenAPI document to `dev-utils/api-docs-json/openapi.json`. That file is not committed |

## Tests

```bat
mvnw.cmd test
```

```sh
./mvnw test
```

These tests use mocks or MockMvc and do not need MongoDB: `TagEntityMigrationTest`, `DeckControllerTest`, `TagControllerTest`, `DeckCoverRequestValidatorTest`, `DeckMapperTest`, `FlashcardMapperTest`, `TagNormalizerTest`, `DeckFlashcardSequenceTest`, `DeckServiceImplTest`, `FlashcardServiceImplTest`, `LibraryServiceImplTest`, `MaintenanceServiceImplTest`, `StudySessionServiceImplTest`, and `TagServiceImplTest`.

These two start the application against `mongodb://localhost:27017/engram-decks` and read or write that database. Do not run them against a library you want to keep. If MongoDB is stopped, the context does not start. If it is running, the tests write to that same database:

- `EngramDecksBackendApplicationTests`
- `FlashcardListIntegrationTest`

To run the rest:

```bat
mvnw.cmd test "-Dtest=!EngramDecksBackendApplicationTests,!FlashcardListIntegrationTest"
```

## Packages

Under `com.engramdecks.api`:

| Package | Role |
| --- | --- |
| `config` | Mongo auditing, OpenAPI, CORS, startup migrations, the IP notice, and the maintenance flag |
| `controller` | REST endpoints |
| `dto` | Request and response records |
| `exception` | Domain exceptions and the global handler |
| `mapper` | Conversion between documents and DTOs |
| `model` | MongoDB documents |
| `repository` | Spring Data |
| `service` | Interfaces and implementations |

Controllers receive request records and return response records. Mapping happens in the services.

## References

- [Spring Boot MongoDB](https://docs.spring.io/spring-boot/4.1.2/reference/data/nosql.html#data.nosql.mongodb)
- [Spring Boot Actuator](https://docs.spring.io/spring-boot/4.1.2/reference/actuator/index.html)
- [springdoc-openapi](https://springdoc.org/)
