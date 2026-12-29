package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import org.geojson.LngLatAlt

/**
 * Converts the `stop_registry_Coordinates` scalar of the stop registry to a position of the GeoJSON library.
 *
 * The value is the `coordinates` member of a GeoJSON point: a JSON array of the longitude and the latitude, such as
 * `[24.93, 60.17]`, in both directions. The stop registry has no altitude.
 *
 * Only the coordinates of a point are supported, because the geometries of the stop places and the quays of Jore4
 * are points. Anything else is rejected with an [IllegalArgumentException]: other values than an array of two
 * numbers, which includes the nested arrays of a polygon, and on the way out a position that has an altitude.
 */
class StopRegistryCoordinatesScalarConverter : ScalarConverter<LngLatAlt> {
    override fun toJson(value: LngLatAlt): Any {
        require(!value.hasAltitude()) { "Stop registry coordinates cannot have an altitude" }
        // Always as decimal numbers: the stop registry does not accept whole numbers here.
        return listOf(value.longitude, value.latitude)
    }

    override fun toScalar(rawValue: Any): LngLatAlt {
        require(rawValue is List<*> && rawValue.size == 2 && rawValue.all { it is Number }) {
            "Stop registry coordinates must be a JSON array of a longitude and a latitude"
        }
        val (longitude, latitude) = rawValue.map { (it as Number).toDouble() }
        return LngLatAlt(longitude, latitude)
    }
}
