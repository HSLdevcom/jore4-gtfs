import graphql.introspection.IntrospectionQueryBuilder;
import graphql.introspection.IntrospectionResultToSchema;
import graphql.language.Document;
import graphql.schema.idl.SchemaPrinter;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * Downloads the GraphQL schema of Hasura and writes it to the schema file that the GraphQL client code is
 * generated from.
 *
 * <p>Run it with {@code mvn initialize -Pgenerate-graphql} while the local Hasura and Tiamat are running. Maven
 * starts this file as a single-file source program ({@code java DownloadSchema.java}), so the project does not
 * have to compile first, and the command also works when the schema file is missing or broken.
 *
 * <p>The introspection query is built here instead of using the one of the GraphQL Maven plugin, because Hasura
 * rejects three parts of the plugin's query: the {@code includeDeprecated} argument of input fields, and the
 * {@code specifiedByURL} and {@code isOneOf} fields.
 *
 * <p>Arguments:
 * <ol>
 *   <li>the properties file that has the settings {@code hasura.url} and {@code hasura.secret}</li>
 *   <li>the schema file to write</li>
 * </ol>
 *
 * <p>When the download fails, the existing schema file is left as it was and the program exits with a non-zero
 * status. The admin secret is never printed.
 */
public final class DownloadSchema {

    private static final String URL_PROPERTY = "hasura.url";
    private static final String SECRET_PROPERTY = "hasura.secret";
    private static final String ADMIN_SECRET_HEADER = "x-hasura-admin-secret";

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofMinutes(2);

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private DownloadSchema() {
    }

    public static void main(final String[] args) {
        if (args.length != 2) {
            System.err.println("Usage: java DownloadSchema.java <config properties file> <schema file>");
            System.exit(2);
        }

        try {
            final Path schemaFile = Path.of(args[1]).toAbsolutePath();
            final Settings settings = readSettings(Path.of(args[0]));

            System.out.println("Downloading the GraphQL schema from " + settings.url());

            final Map<String, Object> introspectionResult = fetchIntrospectionResult(settings);
            final String schema = printSchema(introspectionResult);
            writeSchema(schemaFile, schema);

            System.out.println("Wrote " + schemaFile);
        } catch (final SchemaDownloadException e) {
            System.err.println("Schema download failed: " + e.getMessage());
            System.err.println("The schema file was not changed.");
            System.exit(1);
        }
    }

    private static Settings readSettings(final Path propertiesFile) {
        final Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(propertiesFile)) {
            properties.load(input);
        } catch (final IOException e) {
            throw new SchemaDownloadException("could not read " + propertiesFile + ": " + e);
        }

        return new Settings(
            requireSetting(properties, URL_PROPERTY, propertiesFile),
            requireSetting(properties, SECRET_PROPERTY, propertiesFile)
        );
    }

    private static String requireSetting(final Properties properties, final String name, final Path propertiesFile) {
        final String value = properties.getProperty(name);

        if (value == null || value.isBlank()) {
            throw new SchemaDownloadException("the setting " + name + " has no value in " + propertiesFile);
        }

        return value.trim();
    }

    private static String introspectionQuery() {
        return IntrospectionQueryBuilder.build(
            IntrospectionQueryBuilder.Options.defaultOptions()
                .inputValueDeprecation(false)
                .specifiedByUrl(false)
                .isOneOf(false)
        );
    }

    private static Map<String, Object> fetchIntrospectionResult(final Settings settings) {
        final String url = settings.url();
        final String requestBody = JSON_MAPPER.writeValueAsString(Map.of("query", introspectionQuery()));

        final HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json; charset=utf-8")
                .header(ADMIN_SECRET_HEADER, settings.secret())
                .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                .build();
        } catch (final IllegalArgumentException e) {
            throw new SchemaDownloadException("the Hasura URL " + url + " is not a valid HTTP address");
        }

        final HttpResponse<String> response;
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build()) {
            response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (final IOException e) {
            throw new SchemaDownloadException("could not reach Hasura at " + url + ": " + e);
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SchemaDownloadException("interrupted while waiting for Hasura at " + url);
        }

        if (response.statusCode() != 200) {
            throw new SchemaDownloadException(
                "Hasura at " + url + " answered with the HTTP status " + response.statusCode()
            );
        }

        final Map<String, Object> answer;
        try {
            answer = JSON_MAPPER.readValue(response.body(), new TypeReference<Map<String, Object>>() {
            });
        } catch (final JacksonException e) {
            throw new SchemaDownloadException("the answer of Hasura at " + url + " is not a JSON object");
        }
        // The JSON value null is read as a null reference, without an exception.
        if (answer == null) {
            throw new SchemaDownloadException("the answer of Hasura at " + url + " is not a JSON object");
        }

        final List<String> errorMessages = errorMessages(answer.get("errors"));
        if (!errorMessages.isEmpty()) {
            throw new SchemaDownloadException(
                "Hasura at " + url + " answered the introspection query with errors: " + errorMessages
            );
        }

        if (answer.get("data") instanceof Map<?, ?> data && data.get("__schema") != null) {
            @SuppressWarnings("unchecked") final Map<String, Object> introspectionResult = (Map<String, Object>) data;
            return introspectionResult;
        }

        throw new SchemaDownloadException("Hasura at " + url + " answered the introspection query without data");
    }

    private static List<String> errorMessages(final Object errors) {
        final List<String> messages = new ArrayList<>();

        if (errors instanceof List<?> errorList) {
            for (final Object error : errorList) {
                if (error instanceof Map<?, ?> errorObject && errorObject.get("message") != null) {
                    messages.add(String.valueOf(errorObject.get("message")));
                } else {
                    messages.add("(an error without a message)");
                }
            }
        }

        return messages;
    }

    private static String printSchema(final Map<String, Object> introspectionResult) {
        final Document schemaDocument;
        try {
            schemaDocument = new IntrospectionResultToSchema().createSchemaDefinition(introspectionResult);
        } catch (final RuntimeException e) {
            throw new SchemaDownloadException("the introspection result could not be turned into a schema: " + e);
        }

        final String schema = new SchemaPrinter().print(schemaDocument);

        return schema.endsWith("\n") ? schema : schema + "\n";
    }

    private static void writeSchema(final Path schemaFile, final String schema) {
        // Written to a temporary file first, so that a failed write cannot leave half a schema behind.
        final Path temporaryFile = schemaFile.resolveSibling(schemaFile.getFileName() + ".download");

        try {
            Files.writeString(temporaryFile, schema, StandardCharsets.UTF_8);
            Files.move(
                temporaryFile,
                schemaFile,
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            );
        } catch (final IOException e) {
            try {
                Files.deleteIfExists(temporaryFile);
            } catch (final IOException ignored) {
                // The temporary file is left behind; the schema file itself is still untouched.
            }
            throw new SchemaDownloadException("could not write " + schemaFile + ": " + e);
        }
    }

    private record Settings(String url, String secret) {
    }

    private static final class SchemaDownloadException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        SchemaDownloadException(final String message) {
            super(message);
        }
    }
}
