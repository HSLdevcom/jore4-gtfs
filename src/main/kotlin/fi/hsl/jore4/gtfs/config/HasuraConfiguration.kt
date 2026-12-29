package fi.hsl.jore4.gtfs.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * Connection settings of Hasura, bound from the properties `hasura.url` and `hasura.secret` (the environment
 * variables `HASURA_URL` and `HASURA_SECRET`).
 *
 * Both settings are required. Creating the configuration with a blank value fails with an
 * [IllegalArgumentException] that names the missing property, which stops the application at start.
 *
 * This is not a data class on purpose: the generated `toString` would print the secret.
 *
 * @param[url] The GraphQL endpoint of Hasura, for example `http://localhost:3201/v1/graphql`
 * @param[secret] The Hasura admin secret. It must never be logged.
 */
@ConfigurationProperties(prefix = "hasura")
class HasuraConfiguration(
    val url: String,
    val secret: String
) {
    init {
        require(url.isNotBlank()) { "The setting hasura.url (HASURA_URL) is missing or blank" }
        require(secret.isNotBlank()) { "The setting hasura.secret (HASURA_SECRET) is missing or blank" }
    }
}
