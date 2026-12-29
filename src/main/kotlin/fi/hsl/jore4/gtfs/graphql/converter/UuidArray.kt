package fi.hsl.jore4.gtfs.graphql.converter

import java.util.UUID

/**
 * The value of the `_uuid` scalar: a PostgreSQL array of UUIDs. An element can be null.
 *
 * A wrapper class is needed, because the generated client refers to the type of a scalar by a class name, which
 * cannot carry a type argument. It is not a value class, because Jackson does not support them.
 */
data class UuidArray(
    val content: List<UUID?>
)
