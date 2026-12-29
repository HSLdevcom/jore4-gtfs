# jore4-gtfs

A Spring Boot server application for importing and exporting [GTFS](https://gtfs.org/) data in Jore4.

Neither the import nor the export is implemented yet. For now, the service has a health endpoint and a GraphQL client
for Hasura.

## Development

### Necessary tools

- JDK 25
- Maven 3.8.8 or newer
- Docker with Docker Compose, for the dependencies
- [GitHub CLI](https://cli.github.com/) (`gh`), signed in, for downloading the Docker Compose bundle
- `curl`, for reloading the Hasura metadata when the dependencies are started

### Commands

`development.sh` provides the commands for local development:

- `build` builds the service with Maven
- `build:clean` does the same, but removes the results of previous builds first
- `start:deps` starts the Jore4 database (port 6432), Tiamat (port 3010), Hasura (port 3201), the auth service
  (port 3200) and the identity provider (port 9400) in Docker containers, waits until they are healthy and then reloads
  the Hasura metadata
- `run` runs the service on port 8080
- `stop` stops the Docker containers
- `remove` stops and removes the Docker containers
- `test` runs the tests that need no Docker containers
- `help` shows the usage information

`start:deps` downloads the Docker Compose files from
[jore4-docker-compose-bundle](https://github.com/HSLdevcom/jore4-docker-compose-bundle) to the `docker` directory, and
removes every untracked file from that directory first. By default, the latest version is used. To use another one, give
a commit reference in the `BUNDLE_REF` environment variable.

The containers have the same names and ports as in the development environments of the other Jore4 services, so stop
those before running `start:deps`.

Hasura tracks tables that the auth service creates, and the auth service does not start without the identity provider.
That is why `start:deps` starts them as well. Hasura may still start before everything it tracks is available, so
`start:deps` reloads the Hasura metadata at the end, and fails if the metadata does not become consistent.

Building the service and running the default tests need no containers. Refreshing the GraphQL schema and running the
Hasura tests need them.

### Running the service

Start the service:

```sh
./development.sh run
```

When it is running, the health endpoint answers with status 200 and a JSON body that has `"status":"UP"`:

```sh
curl --fail http://localhost:8080/actuator/health
```

### Tests and code style

`mvn clean verify` builds the service, runs the tests and checks the code style with
[ktlint](https://github.com/pinterest/ktlint). To run only the ktlint check, use `mvn ktlint:check`.

The tests that need the Docker containers have the JUnit tag `integration` and are left out by default. To run them
as well, start the dependencies and use the `all-tests` profile:

```sh
./development.sh start:deps
mvn clean verify -Pall-tests
```

These tests need no data in the database. They insert their own rows through Hasura, read them back and delete them, and
they neither change nor delete other rows. The rows are drafts and have `jore4-gtfs integration test data` in their
names.

### Hasura settings

The service reads data from Hasura over GraphQL. It has two settings for that:

| Setting         | Environment variable | Meaning                               |
| --------------- | -------------------- | ------------------------------------- |
| `hasura.url`    | `HASURA_URL`         | URL of the GraphQL endpoint of Hasura |
| `hasura.secret` | `HASURA_SECRET`      | Admin secret of Hasura                |

The values are set at build time from `profiles/<profile>/config.properties`, and an environment variable overrides the
built-in value at run time. There are two profiles:

- `dev` is the default. It has the URL and the admin secret of the Hasura that `start:deps` starts.
- `prod` is selected with `mvn clean verify -Pprod`. It has the URL of Hasura inside the cluster and no admin secret, so
  the secret has to be given in `HASURA_SECRET`.

The service does not start when either setting is blank.

For now, the service uses the admin secret of Hasura, which gives it access to everything in Hasura.

### GraphQL schema and queries

`src/main/resources/schema.graphql` is a copy of the GraphQL schema of Hasura, including the part that comes from
Tiamat. The file is not edited by hand. Refresh it when the schema of
[jore4-hasura](https://github.com/HSLdevcom/jore4-hasura) or Tiamat has changed:

```sh
./development.sh start:deps
mvn initialize -Pgenerate-graphql
```

Then commit the changed `schema.graphql`. The command reads the schema from the local Hasura with the settings of the
`dev` profile. Tiamat has to be running as well, or its part is missing from the schema.

The GraphQL queries of the service belong in `src/main/resources/graphql`. From the queries and the schema, the build
generates the client code to `target/generated-sources/graphql`, in the package `fi.hsl.jore4.gtfs.generated`. The
generated code is not committed. To add a query, add a `.graphql` file to that directory and build the service.

The service has no queries yet, so the directory does not exist. The code generator fails when it finds no queries,
which is why the `no-service-queries` profile of `pom.xml` leaves that step out for as long as the directory is missing.

The queries that only the tests use are in `src/test/resources/graphql`. Their client code is generated to
`target/generated-test-sources/graphql`, in the package `fi.hsl.jore4.gtfs.test.generated`, so it does not end up in the
service.

The custom scalars of the schema are converted to Kotlin and Java types by the converters of the package
`fi.hsl.jore4.gtfs.graphql.converter`. They are set for both kinds of queries in `pom.xml`. The `keyValues` of the stop
registry are a list of objects and not a scalar, so the generated client cannot convert them. Read them as a map with
`toKeyValueMap` of the same package.

## Technical documentation

The service is written in Kotlin. The code is in the `fi.hsl.jore4.gtfs` package.

The server configuration is in `src/main/resources/application.properties`. Only the health endpoint of Spring Boot
Actuator is exposed over HTTP.

GTFS data is to be handled with the
[onebusaway-gtfs](https://github.com/OneBusAway/onebusaway-gtfs-modules) library.

### Coding conventions

Code should be written using [standard Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).

Also:

- ktlint is run automatically during build and will fail the build if any warnings are found
- Additionally, minimize the use of mutable variables, using `val` whenever possible.

## License

The project is licensed under the [EUPL](LICENSE).
