package fi.hsl.jore4.gtfs.graphql.converter

/**
 * Reads and writes the text form that PostgreSQL has for an array of one dimension, such as `{a,"b c",NULL}`.
 *
 * An element is in double quotes when it is empty, is the word `NULL`, or has a comma, a brace, a double quote, a
 * backslash or white space. Inside the quotes a double quote and a backslash are escaped with a backslash. An
 * unquoted `NULL`, in any case, is a null element.
 */
internal object PostgresArrayLiteral {
    private const val NULL_WORD = "NULL"
    private const val SPECIAL_CHARACTERS = "{},\"\\"

    /**
     * Reads the elements of an array literal as texts. A null element is null.
     *
     * @param[rawValue] The value that the GraphQL client read from the response
     * @param[scalar] The name of the scalar, for the error message
     * @throws IllegalArgumentException when the value is not an array literal of one dimension
     */
    fun parse(
        rawValue: Any,
        scalar: String
    ): List<String?> {
        val literal = requireText(rawValue, scalar)

        fun malformed(): Nothing = throw IllegalArgumentException("Not a $scalar array literal: '$literal'")

        if (literal.length < 2 || literal.first() != '{' || literal.last() != '}') malformed()

        val end = literal.length - 1
        val elements = mutableListOf<String?>()
        if (end == 1) return elements

        var position = 1
        while (true) {
            val element = StringBuilder()
            val quoted = literal[position] == '"'
            if (quoted) {
                position++
                while (position < end && literal[position] != '"') {
                    // A backslash makes the next character a part of the element.
                    if (literal[position] == '\\') position++
                    if (position >= end) malformed()
                    element.append(literal[position])
                    position++
                }
                if (position >= end) malformed()
                position++
            } else {
                while (position < end && literal[position] != ',') {
                    if (literal[position] in SPECIAL_CHARACTERS) malformed()
                    element.append(literal[position])
                    position++
                }
                if (element.isEmpty()) malformed()
            }

            elements.add(if (!quoted && element.toString().equals(NULL_WORD, ignoreCase = true)) null else "$element")

            if (position == end) return elements
            if (literal[position] != ',') malformed()
            position++
            // A comma must be followed by an element.
            if (position == end) malformed()
        }
    }

    /**
     * Writes the elements as an array literal, in the form PostgreSQL itself writes it.
     */
    fun format(elements: List<String?>): String = elements.joinToString(",", "{", "}") { formatElement(it) }

    private fun formatElement(element: String?): String =
        when {
            element == null -> NULL_WORD
            needsQuotes(element) -> "\"" + element.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
            else -> element
        }

    private fun needsQuotes(element: String): Boolean =
        element.isEmpty() ||
            element.equals(NULL_WORD, ignoreCase = true) ||
            element.any { it in SPECIAL_CHARACTERS || it.isWhitespace() }
}
