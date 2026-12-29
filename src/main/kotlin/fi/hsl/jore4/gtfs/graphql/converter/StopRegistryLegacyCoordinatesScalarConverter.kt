package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter

/**
 * Converts the `stop_registry_legacyCoordinates` scalar of the stop registry.
 *
 * The value is a JSON array of positions, each as longitude and latitude, such as `[[24.93, 60.17]]`, in both
 * directions. Anything else is rejected with an [IllegalArgumentException].
 */
class StopRegistryLegacyCoordinatesScalarConverter : ScalarConverter<StopRegistryLegacyCoordinates> {
    override fun toJson(value: StopRegistryLegacyCoordinates): Any = value.positions.map(::writePosition)

    override fun toScalar(rawValue: Any): StopRegistryLegacyCoordinates {
        require(rawValue is List<*>) { "Stop registry coordinates must be a JSON array" }
        return StopRegistryLegacyCoordinates(rawValue.map(::readPosition))
    }
}
