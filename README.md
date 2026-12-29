# jore4-gtfs

A Spring Boot server application for importing and exporting [GTFS](https://gtfs.org/) data in Jore4.

Neither the import nor the export is implemented yet. For now, the service only has a health endpoint.

## Development

### Necessary tools

- JDK 25
- Maven 3.8.8 or newer
- Docker with Docker Compose, for the dependencies
- [GitHub CLI](https://cli.github.com/) (`gh`), signed in, for downloading the Docker Compose bundle

### Commands

`development.sh` provides the commands for local development:

- `build` builds the service with Maven
- `build:clean` does the same, but removes the results of previous builds first
- `start:deps` starts the Jore4 database (port 6432), Tiamat (port 3010) and Hasura (port 3201) in Docker containers
  and waits until they are healthy
- `run` runs the service on port 8080
- `stop` stops the Docker containers
- `remove` stops and removes the Docker containers
- `test` runs all tests
- `help` shows the usage information

`start:deps` downloads the Docker Compose files from
[jore4-docker-compose-bundle](https://github.com/HSLdevcom/jore4-docker-compose-bundle) to the `docker` directory, and
removes every untracked file from that directory first. By default, the latest version is used. To use another one, give
a commit reference in the `BUNDLE_REF` environment variable.

The containers have the same names and ports as in the development environments of the other Jore4 services, so stop
those before running `start:deps`.

The service does not use the containers yet, so it can be built, tested and run without them.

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
