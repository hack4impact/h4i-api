# H4I Data API

The API for Hack4Impact's volunteers, chapters, partners and projects. It's written in Kotlin with Spring Boot and stores its data in PostgreSQL.

## Run

Install these first:

- [Git](https://git-scm.com/downloads), to download the code. On Windows it includes Git Bash, which runs the commands below.
- [JDK 25](https://adoptium.net/temurin/releases/?version=25), because Gradle and the API both run on Java. Gradle itself comes with the repo.
- [Docker Desktop](https://www.docker.com/products/docker-desktop/), because the tests and the local API each start their own PostgreSQL in a container. Keep it running while you work.

Download the code:

```sh
git clone https://github.com/hack4impact/h4i-api.git
cd h4i-api
```

Compile and run the tests:

```sh
./gradlew build
```

Start PostgreSQL and the API on `http://localhost:8080`:

```sh
API_AUDIENCES=<client-id> ./gradlew bootRun
```

`API_AUDIENCES` is the [Google OAuth client ID](https://console.cloud.google.com/apis/credentials) that sign-in tokens must be issued to. The API won't start without it, but any text works if you only need the public paths.

To check that it's running, open `http://localhost:8080/api/public/chapters`. A new database returns an empty list, `[]`.

## Deploy

A push to `main`, `develop` or `khoa` that passes the tests publishes `ghcr.io/hack4impact/h4i-api`, tagged with the branch name and the commit SHA. Servers download that image, so they don't need the code or Java.

If the image is private, first run `docker login ghcr.io` on the server with a token that can read packages.

### Production

Put `deploy/compose.yml` in a folder on the server, next to a `.env` file with these settings:

| Setting         | Value                                                                        |
| --------------- | ---------------------------------------------------------------------------- |
| `DB_PASSWORD`   | Database password                                                            |
| `API_AUDIENCES` | Google client IDs, separated by commas                                       |
| `API_TAG`       | Optional image tag, `main` by default. Use a commit SHA to pin or roll back. |
| `API_PORT`      | Optional local port, `8082` by default                                       |

Start or update it from that folder:

```sh
docker compose up -d --pull always --wait
```

The API only listens on `127.0.0.1`, so it needs a reverse proxy such as Caddy in front of it.

### Staging

Copy the contents of `deploy/staging` to a folder on the staging server. Copy `.env.example` to `.env`, fill it in, and start it with the same command as production. It listens on `127.0.0.1:8083`.

Staging has its own database with two accounts. `h4i_migrator` owns the tables and runs migrations. The API uses `h4i_api`, which can read and write rows but can't change the tables.

The database starts empty. To load a copy of production without personal details:

1. On production, export the database. Using the container's own `pg_dump` keeps the versions the same.

   ```sh
   docker exec <postgres-container> pg_dump -U <user> --no-owner --no-privileges <database> | gzip > h4i.sql.gz
   ```

2. Copy the file to the staging folder. From your own machine, `scp -3 production:h4i.sql.gz staging:` copies it between the servers.
3. On staging, replace the database. The first command deletes staging's current data. If a command fails, the rest don't run.

   ```sh
   docker compose down -v &&
   docker compose up -d db --wait &&
   gunzip -c h4i.sql.gz | docker compose exec -T db psql -v ON_ERROR_STOP=1 -U h4i_migrator -d h4i_staging &&
   docker compose exec -T db psql -U h4i_migrator -d h4i_staging < anonymize.sql &&
   docker compose up -d --pull always --wait
   ```

   After a failure, run `docker compose down -v` before trying again. The database may still hold real personal details, and starting the API would expose them.

4. Delete `h4i.sql.gz` from both servers, because it contains real personal details.

## API

Requests and responses are JSON. Errors use the [problem details](https://www.rfc-editor.org/rfc/rfc9457) format. If a request breaks a database rule, `constraint` names the rule when the database reports one.

`/actuator/health/readiness` shows whether the API is ready, and `/actuator/info` shows its version.

### Public paths

These only support `GET` and don't need a token.

| Path                                                        | Fields                                                                                   |
| ----------------------------------------------------------- | ---------------------------------------------------------------------------------------- |
| `/api/public/chapters`, `/api/public/chapters/{code}`       | `id`, `code`, `name`, `academicInstitutionId`, `status`, `website`, `email`, `foundedOn` |
| `/api/public/chapters/{code}/projects`                      | Same as projects                                                                         |
| `/api/public/chapters/{code}/partners`                      | Same as partners                                                                         |
| `/api/public/projects`, `/api/public/projects/{id}`         | `id`, `name`, `description`                                                              |
| `/api/public/projects/{id}/artifacts`                       | `id`, `type`, `link`                                                                     |
| `/api/public/partners`, `/api/public/partners/{id}`         | `id`, `name`, `description`, `website`                                                   |
| `/api/public/institutions`, `/api/public/institutions/{id}` | `id`, `name`                                                                             |

They show `active` and `supported` chapters, `approved` projects, and partners that aren't `suspended`.

### Signed-in paths

These need a Google ID token from a verified `@hack4impact.org` account, sent as `Authorization: Bearer <token>`. The token must be issued to a client ID in `API_AUDIENCES`.

Each path below is a list that supports `GET` and `POST`. Add `/{id}` for one item, which supports `GET`, `PUT` and `DELETE`. Chapters use their `code` instead of an ID.

| Path                                                | Notes                                                                |
| --------------------------------------------------- | -------------------------------------------------------------------- |
| `/api/volunteers`                                   |                                                                      |
| `/api/volunteers/{id}/emails`                       |                                                                      |
| `/api/volunteers/{id}/accounts`                     |                                                                      |
| `/api/volunteers/{id}/academic-profiles`            |                                                                      |
| `/api/volunteers/{id}/professional-profiles`        |                                                                      |
| `/api/chapters`                                     |                                                                      |
| `/api/chapters/{code}/memberships`                  | Past and current                                                     |
| `/api/chapters/{code}/leadership-assignments`       | Past and current                                                     |
| `/api/chapters/{code}/engagements`                  | Past and current. Links a chapter to a project and partner.          |
| `/api/chapters/{code}/engagements/{id}/assignments` | Past and current. Links a volunteer to an engagement.                |
| `/api/projects`                                     |                                                                      |
| `/api/projects/{id}/artifacts`                      |                                                                      |
| `/api/project-roles`                                |                                                                      |
| `/api/partners`                                     |                                                                      |
| `/api/partners/{id}/contacts`                       |                                                                      |
| `/api/institutions`                                 |                                                                      |
| `/api/institutions/{id}/terms`                      |                                                                      |
| `/api/addresses`                                    |                                                                      |
| `/api/leadership-roles`                             | `areas` is a list of leadership area IDs                             |
| `/api/leadership-areas`                             |                                                                      |

These lists only support `GET`:

| Path                                                                            | Shows                        |
| ------------------------------------------------------------------------------- | ---------------------------- |
| `/api/chapters/{code}/volunteers`, `/leaders`, `/projects`, `/partners`         | Current ones                 |
| `/api/volunteers/{id}/projects`                                                 | Current ones                 |
| `/api/projects/{id}/engagements`                                                | Past and current engagements |

`PUT` replaces the whole item, so send every field. Optional fields you leave out are cleared.

Deleting a volunteer, chapter, project or partner hides it but keeps the row. The API returns `409` if it still has memberships, assignments or engagements without an end date, so end those first. Deleting anything else removes the row.
