package fi.hsl.jore4.gtfs.graphql.converter

import java.time.LocalDate

/**
 * The value of the `daterange` scalar: a range of dates as PostgreSQL has it.
 */
sealed interface DateRange {
    /**
     * The empty range, which contains no date. PostgreSQL writes it as `empty`.
     */
    data object Empty : DateRange

    /**
     * A range between two bounds.
     *
     * @param[lower] The first bound, or null when the range has no beginning
     * @param[upper] The last bound, or null when the range has no end
     */
    data class Between(
        val lower: Bound?,
        val upper: Bound?
    ) : DateRange

    /**
     * One end of a range.
     *
     * @param[date] The date of the bound
     * @param[inclusive] Whether the date itself belongs to the range
     */
    data class Bound(
        val date: LocalDate,
        val inclusive: Boolean
    )
}
