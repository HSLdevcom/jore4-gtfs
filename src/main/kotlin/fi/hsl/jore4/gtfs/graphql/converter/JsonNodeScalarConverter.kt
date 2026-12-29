package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.converter.ScalarConverter
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
 * Converts the `jsonb` scalar to a JSON tree, so that nested objects, arrays and nulls survive in both
 * directions.
 *
 * The fields whose name ends in `_i18n` hold a localized string: see [LocalizedString.fromJson].
 */
class JsonNodeScalarConverter : ScalarConverter<JsonNode> {
    override fun toJson(value: JsonNode): Any = value

    override fun toScalar(rawValue: Any): JsonNode = MAPPER.valueToTree(rawValue)

    private companion object {
        val MAPPER: JsonMapper = JsonMapper.builder().build()
    }
}
