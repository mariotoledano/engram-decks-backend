[English](README.md) | **Español**

# Engram Decks API

API REST de mazos y tarjetas. Java 21, Spring Boot 4.1 y MongoDB.

No hay usuarios ni contraseña. Quien pueda abrir el puerto 8080 puede leer, cambiar y borrar todos los mazos. Sirve para un teléfono en la misma Wi-Fi. No abras ese puerto en el router.

## Requisitos

- JDK 21
- MongoDB escuchando en `localhost:27017`

La cadena de conexión está en `src/main/resources/application.properties`:

```properties
spring.mongodb.uri=mongodb://localhost:27017/engram-decks
```

No lleva usuario ni contraseña. Deja MongoDB atado a localhost. Si lo pones a escuchar en todas las interfaces, la base queda abierta en la red.

## Arranque

Windows:

```bat
dev-utils\init-api.bat
```

O con Maven:

```bat
mvnw.cmd spring-boot:run
```

Unix:

```sh
./mvnw spring-boot:run
```

La API escucha en el puerto 8080, en todas las interfaces del ordenador. Al arrancar escribe un bloque como este:

```text
Health:  http://localhost:8080/actuator/health
Swagger: http://localhost:8080/swagger-ui.html
In engram-decks-mobile use path:
 http://192.168.x.x:8080
```

Esa IP es la que hay que pegar en la app (Configuración, Servidor, Conectar). `localhost` en el teléfono es el propio teléfono.

En Windows el firewall suele bloquear la entrada al 8080 la primera vez. Hay que permitir Java en redes privadas. El teléfono y el ordenador tienen que estar en la misma Wi-Fi. Algunas redes de invitados aíslan los dispositivos entre sí: misma red, y aun así el teléfono no llega al PC.

## Red de casa

- No reenvíes el puerto 8080 en el router y no publiques la API en Internet.
- El tráfico va en HTTP, sin cifrado. En una Wi-Fi de confianza basta para esta prueba.
- Swagger (`/swagger-ui.html`) y el JSON de OpenAPI (`/v3/api-docs`) describen todas las rutas. Están pensados para quien tiene el servidor delante.
- Actuator solo expone `/actuator/health`, sin detalles de componentes.
- El borrado masivo está apagado (`engram.maintenance.enabled=false`). Para activarlo en un ordenador de confianza, pon la propiedad a `true` y reinicia. Cada borrado pide el cuerpo `{ "confirm": "BORRAR" }`. Esa palabra no es una credencial: sale en la documentación en cuanto la ruta existe.
- Un navegador en la red local puede llamar a `/api/**` y a `/actuator/health` desde `localhost`, `127.0.0.1`, `192.168.*`, `10.*` y `172.16.*`–`172.31.*` (el rango del hotspot del iPhone). La app nativa no usa CORS. No se aceptan orígenes `https` ni direcciones públicas.

## Datos de ejemplo

El script borra las etiquetas, los mazos y las tarjetas de `engram-decks` y carga unos de muestra. MongoDB tiene que estar en marcha.

```bat
mongosh "mongodb://localhost:27017/engram-decks" --file dev-utils\mongo\seed-dev.mongodb.js
```

## Comprobar

- Salud: http://localhost:8080/actuator/health (`{"status":"UP"}`)
- Swagger: http://localhost:8080/swagger-ui.html
- Contrato vivo: http://localhost:8080/v3/api-docs
- Prefijo: `/api/v1`

| Método | Ruta |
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

`GET /api/v1/library` devuelve todas las etiquetas, todos los mazos y todas las tarjetas en un JSON descargable (`tags` en la raíz, `tagIds` en mazos y tarjetas). Borrar una etiqueta la desvincula de mazos y tarjetas sin borrarlos. Borrar un mazo quita ese id de las tarjetas; una tarjeta que sigue en otro mazo no se borra. `POST /api/v1/decks/{deckId}/flashcards` enlaza la tarjeta solo con el id de la ruta e ignora `deckIds` del cuerpo. `PUT .../flashcards/{flashcardId}` enlaza una tarjeta que ya existe. La vista previa de una sesión de estudio no crea un mazo. Guardarla crea un mazo y enlaza tarjetas existentes. Las rutas de mantenimiento solo existen si `engram.maintenance.enabled=true`. Mientras están apagadas, llamarlas responde 500 con el mensaje genérico, igual que una ruta que no existe. Esa respuesta no incluye la configuración ni el contenido de la base.

## Utilidades

| Archivo | Para qué |
| --- | --- |
| `dev-utils/init-api.bat` | Arranca la API. Comprueba Java y que haya algo en el puerto 27017 |
| `dev-utils/mongo/seed-dev.mongodb.js` | Borra y vuelve a cargar etiquetas, mazos y tarjetas de ejemplo |
| `dev-utils/api-docs-json/download-api-docs.bat` | Guarda el OpenAPI en `dev-utils/api-docs-json/openapi.json`. Ese archivo no se versiona |

## Tests

```bat
mvnw.cmd test
```

```sh
./mvnw test
```

Estos tests usan mocks o MockMvc y no necesitan MongoDB: `TagEntityMigrationTest`, `DeckControllerTest`, `TagControllerTest`, `DeckCoverRequestValidatorTest`, `DeckMapperTest`, `FlashcardMapperTest`, `TagNormalizerTest`, `DeckFlashcardSequenceTest`, `DeckServiceImplTest`, `FlashcardServiceImplTest`, `LibraryServiceImplTest`, `MaintenanceServiceImplTest`, `StudySessionServiceImplTest` y `TagServiceImplTest`.

Estos dos arrancan la aplicación contra `mongodb://localhost:27017/engram-decks` y leen o escriben esa base. No los lances contra una biblioteca que quieras conservar. Si MongoDB está parado, el contexto no arranca. Si está en marcha, los tests escriben en esa misma base:

- `EngramDecksBackendApplicationTests`
- `FlashcardListIntegrationTest`

Para correr el resto:

```bat
mvnw.cmd test "-Dtest=!EngramDecksBackendApplicationTests,!FlashcardListIntegrationTest"
```

## Paquetes

Bajo `com.engramdecks.api`:

| Paquete | Rol |
| --- | --- |
| `config` | Auditoría Mongo, OpenAPI, CORS, migraciones al arrancar, el aviso de IPs y la bandera de mantenimiento |
| `controller` | Endpoints REST |
| `dto` | Records de petición y respuesta |
| `exception` | Excepciones de dominio y el manejador global |
| `mapper` | Conversión entre documentos y DTOs |
| `model` | Documentos MongoDB |
| `repository` | Spring Data |
| `service` | Interfaces e implementaciones |

Los controladores reciben records de petición y devuelven records de respuesta. El mapeo ocurre en los servicios.

## Referencias

- [Spring Boot MongoDB](https://docs.spring.io/spring-boot/4.1.2/reference/data/nosql.html#data.nosql.mongodb)
- [Spring Boot Actuator](https://docs.spring.io/spring-boot/4.1.2/reference/actuator/index.html)
- [springdoc-openapi](https://springdoc.org/)
