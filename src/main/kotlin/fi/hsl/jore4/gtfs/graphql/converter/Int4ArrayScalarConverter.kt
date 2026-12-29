package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `_int4` scalar, a PostgreSQL array of integers that Hasura does not translate to a GraphQL list.
 *
 * The value is a PostgreSQL array literal, such as `{1,2,NULL}`, in both directions. The empty array is `{}`.
 *
 * A value that is not such a literal is rejected with an [IllegalArgumentException].
 */
class Int4ArrayScalarConverter : ScalarConverter<Int4Array> {
    override fun toJson(value: Int4Array): Any = PostgresArrayLiteral.format(value.content.map { it?.toString() })

    override fun toScalar(rawValue: Any): Int4Array =
        Int4Array(
            PostgresArrayLiteral.parse(rawValue, "_int4").map { element ->
                element?.let { it.toIntOrNull() ?: throw IllegalArgumentException("Not an integer: '$it'") }
            }
        )
}
