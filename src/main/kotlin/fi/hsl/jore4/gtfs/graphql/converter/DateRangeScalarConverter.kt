package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Converts the `daterange` scalar. The value is a string in the range syntax of PostgreSQL, in both directions:
 * - `[2026-01-01,2027-01-01)`: a square bracket for an inclusive bound, a round one for an exclusive bound;
 * - `[2026-01-01,)` and `(,2027-01-01)`: a missing date for an open end;
 * - `empty`: the empty range.
 *
 * Anything else is rejected with an [IllegalArgumentException]. That includes a range with the bound `infinity`
 * or `-infinity`, which PostgreSQL can hold but [DateRange] cannot.
 */
class DateRangeScalarConverter : ScalarConverter<DateRange> {
    override fun toJson(value: DateRange): Any =
        when (value) {
            is DateRange.Empty -> {
                EMPTY
            }

            is DateRange.Between -> {
                buildString {
                    append(if (value.lower?.inclusive == true) '[' else '(')
                    append(value.lower?.date ?: "")
                    append(',')
                    append(value.upper?.date ?: "")
                    append(if (value.upper?.inclusive == true) ']' else ')')
                }
            }
        }

    override fun toScalar(rawValue: Any): DateRange {
        val literal = requireText(rawValue, "daterange")
        if (literal == EMPTY) return DateRange.Empty

        val match =
            RANGE_PATTERN.matchEntire(literal)
                ?: throw IllegalArgumentException("Not a daterange literal: '$literal'")
        val (opening, lower, upper, closing) = match.destructured

        return DateRange.Between(
            lower = parseBound(lower, inclusive = opening == "[", literal),
            upper = parseBound(upper, inclusive = closing == "]", literal)
        )
    }

    /**
     * Reads one bound. No date is an open end, whichever bracket is next to it.
     */
    private fun parseBound(
        date: String,
        inclusive: Boolean,
        literal: String
    ): DateRange.Bound? =
        try {
            if (date.isEmpty()) null else DateRange.Bound(LocalDate.parse(date), inclusive)
        } catch (exception: DateTimeParseException) {
            throw IllegalArgumentException("Not a date in the daterange literal '$literal': '$date'", exception)
        }

    private companion object {
        const val EMPTY = "empty"

        val RANGE_PATTERN = Regex("""([\[(])([^,]*),([^,]*)([\])])""")
    }
}
