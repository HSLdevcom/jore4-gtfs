package fi.hsl.jore4.gtfs.graphql

import com.expediagroup.graphql.client.jackson.GraphQLClientJacksonSerializer
import com.expediagroup.graphql.client.ktor.GraphQLKtorClient
import com.expediagroup.graphql.client.types.GraphQLClientRequest
import fi.hsl.jore4.gtfs.config.HasuraConfiguration
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.header
import kotlinx.coroutines.runBlocking
import org.springframework.stereotype.Component
import tools.jackson.databind.DeserializationFeature
import tools.jackson.module.kotlin.jacksonMapperBuilder
import java.net.URI

private val LOGGER = KotlinLogging.logger {}

/**
 * GraphQL client for Hasura.
 *
 * Every request is sent with the Hasura admin secret in the [ADMIN_SECRET_HEADER] header. The connection is
 * opened on the first request, so the application starts also when Hasura is not running.
 *
 * The operation name of a request is logged at debug level and the errors of a response at warn level. Request
 * headers and the admin secret are never logged.
 *
 * @param[config] The address and the admin secret of Hasura
 */
@Component
class HasuraClient(
    private val config: HasuraConfiguration
) {
    // Fractions are read as BigDecimal, so that a numeric value reaches its converter with every decimal.
    private val graphQLClient =
        GraphQLKtorClient(
            url = URI(config.url).toURL(),
            httpClient = HttpClient(CIO),
            serializer =
                GraphQLClientJacksonSerializer(
                    jacksonMapperBuilder().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build()
                )
        )

    /**
     * Sends the request to Hasura, waits for the response and returns its data.
     *
     * @throws HasuraRequestException when the response has errors or has no data
     * @throws java.io.IOException or another transport exception, as it comes, when Hasura cannot be reached
     */
    fun <T : Any> sendRequest(request: GraphQLClientRequest<T>): T {
        val operationName = request.operationName
        LOGGER.debug { "Sending the GraphQL request $operationName" }

        val response =
            runBlocking {
                graphQLClient.execute(request) { header(ADMIN_SECRET_HEADER, config.secret) }
            }

        val errorMessages = response.errors.orEmpty().map { it.message }
        val data = response.data
        if (errorMessages.isNotEmpty() || data == null) {
            val exception = HasuraRequestException(operationName, errorMessages)
            LOGGER.warn { exception.message }
            throw exception
        }
        return data
    }

    companion object {
        const val ADMIN_SECRET_HEADER = "x-hasura-admin-secret"
    }
}
