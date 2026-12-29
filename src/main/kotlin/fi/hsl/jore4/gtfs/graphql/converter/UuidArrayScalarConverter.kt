package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.util.UUID

/**
 * Converts the `_uuid` scalar, a PostgreSQL array of UUIDs that Hasura does not translate to a GraphQL list.
 *
 * The value is a PostgreSQL array literal, such as `{123e4567-e89b-12d3-a456-426614174000,NULL}`, in both
 * directions. The empty array is `{}`.
 *
 * A value that is not such a literal is rejected with an [IllegalArgumentException].
 */
class UuidArrayScalarConverter : ScalarConverter<UuidArray> {
    override fun toJson(value: UuidArray): Any = PostgresArrayLiteral.format(value.content.map { it?.toString() })

    override fun toScalar(rawValue: Any): UuidArray =
        UuidArray(PostgresArrayLiteral.parse(rawValue, "_uuid").map { element -> element?.let(UUID::fromString) })
}
