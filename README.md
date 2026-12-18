# H4I Data API

The API for Hack4Impact's volunteers, chapters, partners and projects. It's written in Kotlin with Spring Boot and stores its data in PostgreSQL.

## Run

In order to run the code locally, you'll need to install these first:

- [Git](https://git-scm.com/downloads), to download the code. On Windows it includes Git Bash, which runs the commands below.
- [JDK 25](https://adoptium.net/temurin/releases/?version=25). The repo includes Gradle. Gradle and the API both run on Java.
- [Docker Desktop](https://www.docker.com/products/docker-desktop/). The tests and the local API both run PostgreSQL in Docker. You'll need to keep the Docker running during development.

Download the code:

```sh
git clone https://github.com/hack4impact/h4i-api.git
cd h4i-api
```

Compile and run the tests:

```sh
./gradlew build
```

Create your settings file:

```sh
cp .env.example .env
```

In `.env`, set `API_AUDIENCES` to the [Google OAuth client ID](https://console.cloud.google.com/apis/credentials) that sign-in tokens must be issued to. If you are working on `h4i-web` for example, you'll want the development client ID for that app. If you're just working on the public paths, you can leave the example value. Separate multiple client IDs with commas.

Start PostgreSQL, pgAdmin and the API:

```sh
./gradlew bootRun
```

To check that the API is running, open `http://localhost:8080/api/public/chapters`. A new database should return an empty list, `[]`.

### Database

To look at the local database, open pgAdmin at `http://localhost:5051` while the API is running. Open the `h4i` server and enter the password `h4i`.

pgAdmin uses the `h4i_browser` account, which can read and edit rows but can't change the tables. To change the tables, add a [Flyway](https://documentation.red-gate.com/flyway) migration to `src/main/resources/db/migration`, named like `V4__add_chapter_region.sql`. It runs the next time the API starts. Don't edit a migration that has already been merged, add a new one instead.

If you ran the API before pgAdmin was added, run `docker compose down -v` once to create the new account. This deletes your local data.

## Deploy

Currently any push to `main`, `develop` or `khoa` that passes the tests publishes `ghcr.io/hack4impact/h4i-api`, tagged with the branch name and the commit SHA. The servers that host the API download the image by running the `compose.yml` files in this repository.

Note: This image is public. If we ever make it private, we'll need to run `docker login ghcr.io` on the server with a token that can read packages.

### Staging

There is a staging version of the API at [api-staging.hack4impact.org](https://api-staging.hack4impact.org). Pushes and merges to `khoa` (`develop` in the future) will re-run the CI and publish a new image of the API. However, the staging server does not update automatically. Currently that has to be done manually.

If you need to set up the staging server again, first follow the hardening instructions. Then copy the contents of `deploy/staging` to a folder on the server, copy `.env.example` to `.env` and fill it in.

Start or update it from that folder:

```sh
docker compose up -d --pull always --wait
```

It should listen on `127.0.0.1:8083`.

Staging has its own database with two accounts. `h4i_migrator` owns the tables and runs migrations. The API uses `h4i_api`, which can read and write rows but can't change the tables.

The database starts empty. To load a copy of production without personal details:

1. On production, export the database. Using the container's own `pg_dump` keeps the versions the same.

   ```sh
   docker exec <postgres-container> pg_dump -U <user> --no-owner --no-privileges <database> | gzip > h4i.sql.gz
   ```

2. Copy the file to the staging folder. From your own machine, `scp -3 production:h4i.sql.gz staging:` copies it between the servers. You'll have to use your own access credential for this. If you don't have access, feel free to message Khoa in Slack.
3. On staging, replace the database with the following commands.

   ```sh
   docker compose down -v &&
   docker compose up -d db --wait &&
   gunzip -c h4i.sql.gz | docker compose exec -T db psql -v ON_ERROR_STOP=1 -U h4i_migrator -d h4i_staging &&
   docker compose exec -T db psql -U h4i_migrator -d h4i_staging < anonymize.sql &&
   docker compose up -d --pull always --wait
   ```

   After a failure, run `docker compose down -v` before trying again. The database may still hold real personal details, and starting the API would expose them.

4. Delete `h4i.sql.gz` from both servers.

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

The API only listens on `127.0.0.1`, so it needs a reverse proxy such as Caddy in front of it. Reference the hardening documentation and instructions for how to set that up first.

For production applications consuming this API, you'll need to setup a OAuth client under the API project in Google Cloud in order to get proper authentication and authorization. Contact Khoa in order to get approval for and help with this.

There is a pgAdmin instance of the Postgres database that you can access. You'll need to `ssh` into the server using `ssh -N -L 5050:127.0.0.1:8080 you@staging` and your credentials.

## API

Requests and responses are JSON. Errors use the [problem details](https://www.rfc-editor.org/rfc/rfc9457) format. If a request breaks a database rule, `constraint` names the rule when the database reports one.

`/actuator/health/readiness` shows whether the API is ready, and `/actuator/info` shows its version.

The full reference is at `/swagger-ui.html`, where you can try requests with a Google ID token, and the OpenAPI spec it's built from is at `/v3/api-docs`.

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

| Path                                                | Notes                                                       |
| --------------------------------------------------- | ----------------------------------------------------------- |
| `/api/volunteers`                                   |                                                             |
| `/api/volunteers/{id}/emails`                       |                                                             |
| `/api/volunteers/{id}/accounts`                     |                                                             |
| `/api/volunteers/{id}/academic-profiles`            |                                                             |
| `/api/volunteers/{id}/professional-profiles`        |                                                             |
| `/api/chapters`                                     |                                                             |
| `/api/chapters/{code}/memberships`                  | Past and current                                            |
| `/api/chapters/{code}/leadership-assignments`       | Past and current                                            |
| `/api/chapters/{code}/engagements`                  | Past and current. Links a chapter to a project and partner. |
| `/api/chapters/{code}/engagements/{id}/assignments` | Past and current. Links a volunteer to an engagement.       |
| `/api/projects`                                     |                                                             |
| `/api/projects/{id}/artifacts`                      |                                                             |
| `/api/project-roles`                                |                                                             |
| `/api/partners`                                     |                                                             |
| `/api/partners/{id}/contacts`                       |                                                             |
| `/api/institutions`                                 |                                                             |
| `/api/institutions/{id}/terms`                      |                                                             |
| `/api/addresses`                                    |                                                             |
| `/api/leadership-roles`                             | `areas` is a list of leadership area IDs                    |
| `/api/leadership-areas`                             |                                                             |

These lists only support `GET`:

| Path                                                                    | Shows                        |
| ----------------------------------------------------------------------- | ---------------------------- |
| `/api/chapters/{code}/volunteers`, `/leaders`, `/projects`, `/partners` | Current ones                 |
| `/api/volunteers/{id}/projects`                                         | Current ones                 |
| `/api/projects/{id}/engagements`                                        | Past and current engagements |

`GET /api/me` returns the signed-in volunteer, or `404` if they haven't registered yet. `POST /api/register` registers them, taking their Google ID and email from the token:

```json
{
  "firstName": "Ada",
  "lastName": "Lovelace",
  "type": "student",
  "chapterCode": "umd",
  "memberships": [
    { "startTermId": "<id>", "endTermId": "<id>" },
    { "startTermId": "<id>" }
  ],
  "academicProfile": {
    "major": "Mathematics",
    "degreeType": "BS",
    "graduationTermId": "<id>"
  }
}
```

`type` is `student`, or `alumni` once the graduation term has ended. Each entry in `memberships` is one unbroken stretch in the chapter, with `endTermId` left out if they're still a member, and every term has to come from the chapter's institution. They can also send a `preferredName`, a `professionalProfile` with `employer` and `jobTitle`, their `github` and `linkedin` usernames, and a full `website` link.

`PUT` replaces the whole item, so send every field. Optional fields you leave out are cleared.

Deleting a volunteer, chapter, project or partner hides it but keeps the row. The API returns `409` if it still has memberships, assignments or engagements without an end date, so end those first. Deleting anything else removes the row.
