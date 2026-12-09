# FINT Flyt SiDE Gateway

Receives SiDE student instances, with collections and a main document, and hands them to FINT Flyt through
[flyt-gateway-starter](https://github.com/FINTLabs/fint-flyt-gateway-starter).
C4 diagrams are in [docs/architecture.md](docs/architecture.md).

## About SiDE
SiDE (Sikker deling av elevinformasjon) is a digital tool for secure journaling and sharing of student information with teachers while preserving privacy. It was developed in Nordland fylkeskommune through cross-sector collaboration and launched at Bodin vgs, with strong support from school leaders and public officials. The goal is better, more systematic student follow-up, improved overview, and more efficient resource use, replacing informal notes and corridor conversations. It has been rolled out to upper-secondary schools in Nordland with positive feedback and interest from other regions.

## API

| Method | Path                                                       | Description                                                                               |
|--------|------------------------------------------------------------|-------------------------------------------------------------------------------------------|
| `POST` | `/api/side/instances`                                      | Receives a SiDE instance. `202 Accepted` when it is processed                             |
| `GET`  | `/api/side/instances/{sourceApplicationInstanceId}/status` | The archive case ID of an instance, from history-service. `404` if it is not archived yet |

Only tokens from SiDE's NAM client are accepted (`novari.flyt.security.external`, source application
`SIDE`). The client ID is read from `fint.flyt.side.sso.client-id`, loaded from the secret
`fint-flyt-side-oauth2-client`, which authorization-service owns.

Each overlay sets `server.servlet.context-path` to its prefix, for example `/beta/fintlabs-no`, and the ingress forwards
the full path. The paths above, and `novari.flyt.security.external.paths`, are inside that context path.

Swagger UI is at `/api/side/instances/swagger-ui`, with the OpenAPI document at `/api/side/instances/v3/api-docs` (`.yaml` for YAML).
They lie under `/api`, where flyt-security-starter only allows exact public paths, so each file the UI loads is listed
in `novari.flyt.security.public-paths`. `SwaggerAccessTest` fails if a springdoc upgrade needs another.

## Technology

Spring Boot 4.2, Jackson 3, Java 25 and Kotlin, with flyt-gateway-starter 6 (versions in `gradle/libs.versions.toml`).
The SiDE lists are written as JSON strings in declaration order, as before Jackson 3; `SideMappingServiceTest` pins it.

## Running Locally

Start Kafka on `localhost:9092` with `docker compose up -d` (`--profile tools` adds Kafdrop on http://localhost:19000),
then run `./gradlew bootRun --args='--spring.profiles.active=local-staging'`.

- Calls need a token from SiDE's NAM client, and `fint.flyt.side.sso.client-id` set to that client ID.
- The status endpoint asks `fint-flyt-history-service` on `http://localhost:8083`.
- The gateway calls FLYT services with `fint-flyt-authorization-oauth2-client` and file-service with
  `fint-flyt-file-oauth2-client`, so set `FINT_FLYT_AUTHORIZATION_SSO_CLIENT_ID`,
  `FINT_FLYT_AUTHORIZATION_SSO_CLIENT_SECRET`, `FINT_SSO_CLIENT_ID` and `FINT_SSO_CLIENT_SECRET` from a beta namespace.

`./gradlew check` runs the tests and ktlint.

## Dependency Locking

The build uses [Gradle dependency locking](https://docs.gradle.org/current/userguide/dependency_locking.html), so every build resolves exactly the same direct and transitive versions. The locked versions live in the committed `gradle.lockfile` files. A pull request therefore shows every transitive version change it causes. Gradle plugins are not locked, because Dependabot only updates `gradle.lockfile`; their versions are pinned in `gradle/libs.versions.toml` instead.

**Automatic (Dependabot):** Dependabot updates the lockfiles in its own pull requests, so no manual step is needed. If two Dependabot pull requests conflict in a lockfile, Dependabot rebases the remaining one after the first is merged. If it does not, comment `@dependabot recreate` on the pull request.

**Manual:** Any change you make by hand that affects dependency resolution requires regenerating the lockfiles. That covers versions, constraints, and adding or removing a dependency:

```bash
./gradlew dependencies --write-locks
```

Commit the updated lockfiles together with the change. If you forget, the build fails both locally and in CI with an error saying the resolved version "is not part of the dependency lock state".
