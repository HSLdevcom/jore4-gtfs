package fi.hsl.jore4.gtfs.graphql

/**
 * Thrown when Hasura answers a GraphQL request with errors or without data.
 *
 * The message has the operation name and the error messages of Hasura. It never has request headers or the
 * admin secret.
 *
 * @param[operationName] The name of the GraphQL operation that failed, if the request has one
 * @param[errorMessages] The error messages from the response. Empty when the response had neither errors nor
 * data.
 */
class HasuraRequestException(
    val operationName: String?,
    val errorMessages: List<String>
) : RuntimeException(
        "GraphQL request ${operationName ?: "(unnamed)"} failed: " +
            errorMessages.ifEmpty { listOf("the response has no data") }.joinToString("; ")
    )
