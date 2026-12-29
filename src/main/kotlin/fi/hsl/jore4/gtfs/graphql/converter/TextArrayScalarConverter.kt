package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `_text` scalar, a PostgreSQL array of texts that Hasura does not translate to a GraphQL list.
 *
 * The value is a PostgreSQL array literal, such as `{bus,"a, b",NULL}`, in both directions. The empty array is
 * `{}`. An element is in double quotes when it is empty, is the word `NULL`, or has a comma, a brace, a double
 * quote, a backslash or white space; inside the quotes a double quote and a backslash are escaped with a
 * backslash. An unquoted `NULL` is a null element.
 *
 * A value that is not such a literal is rejected with an [IllegalArgumentException].
 */
class TextArrayScalarConverter : ScalarConverter<TextArray> {
    override fun toJson(value: TextArray): Any = PostgresArrayLiteral.format(value.content)

    override fun toScalar(rawValue: Any): TextArray = TextArray(PostgresArrayLiteral.parse(rawValue, "_text"))
}
