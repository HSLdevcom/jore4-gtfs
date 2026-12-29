package fi.hsl.jore4.gtfs.graphql.converter

/**
 * A position in the stop registry, in WGS 84 degrees.
 */
data class StopRegistryPosition(
    val longitude: Double,
    val latitude: Double
)

/**
 * The value of the `stop_registry_Coordinates` scalar: the positions of a geometry in the stop registry. The form
 * follows the type of the geometry, as the `coordinates` member of GeoJSON does.
 */
sealed interface StopRegistryCoordinates {
    /**
     * A geometry without positions.
     */
    data object Empty : StopRegistryCoordinates

    /**
     * The position of a point.
     */
    data class Point(
        val position: StopRegistryPosition
    ) : StopRegistryCoordinates

    /**
     * The positions of a line string, in order.
     *
     * @throws IllegalArgumentException when there are no positions
     */
    data class LineString(
        val positions: List<StopRegistryPosition>
    ) : StopRegistryCoordinates {
        init {
            require(positions.isNotEmpty()) { "A line string must have a position" }
        }
    }

    /**
     * The rings of a polygon: the outer ring first, then the holes. Each ring is a list of positions.
     *
     * @throws IllegalArgumentException when there are no rings, or a ring has no positions
     */
    data class Polygon(
        val rings: List<List<StopRegistryPosition>>
    ) : StopRegistryCoordinates {
        init {
            require(rings.isNotEmpty() && rings.none { it.isEmpty() }) {
                "A polygon must have a ring, and every ring a position"
            }
        }
    }

    /**
     * The polygons of a multipolygon.
     *
     * @throws IllegalArgumentException when there are no polygons
     */
    data class MultiPolygon(
        val polygons: List<Polygon>
    ) : StopRegistryCoordinates {
        init {
            require(polygons.isNotEmpty()) { "A multipolygon must have a polygon" }
        }
    }
}

/**
 * The value of the `stop_registry_legacyCoordinates` scalar: the positions of a geometry in the stop registry, in
 * the older form that is always a list of positions.
 */
data class StopRegistryLegacyCoordinates(
    val positions: List<StopRegistryPosition>
)
