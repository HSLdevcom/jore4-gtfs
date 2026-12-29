package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import org.geojson.GeoJsonObject
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper

/**
 * Converts the `geography` and `geometry` scalars. The value is a GeoJSON object, such as a `Point` or a
 * `LineString`, and the result is the matching subclass of [GeoJsonObject].
 *
 * The coordinates may have an altitude as the third number, and the object may have a `crs` member; both are
 * kept in both directions.
 *
 * A value that is not a GeoJSON object is rejected with an [IllegalArgumentException].
 */
class GeoJsonScalarConverter : ScalarConverter<GeoJsonObject> {
    /**
     * Returns the object as it is. The client writes it as JSON with the annotations of the GeoJSON library, and
     * adds the `type` member by itself. If a JSON tree were returned here, the client would write the class name
     * of the tree as the `type`.
     */
    override fun toJson(value: GeoJsonObject): Any = value

    override fun toScalar(rawValue: Any): GeoJsonObject {
        require(rawValue is Map<*, *>) { "A GeoJSON value must be a JSON object" }
        try {
            return MAPPER.convertValue(rawValue, GeoJsonObject::class.java)
        } catch (exception: JacksonException) {
            // The message of Jackson is left out of the message here, because it can be long. It is in the cause.
            throw IllegalArgumentException("Not a GeoJSON object of a known type", exception)
        }
    }

    private companion object {
        val MAPPER: JsonMapper = JsonMapper.builder().build()
    }
}
