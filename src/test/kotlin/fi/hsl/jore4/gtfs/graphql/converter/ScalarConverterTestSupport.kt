package fi.hsl.jore4.gtfs.graphql.converter

import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

private val mapper = JsonMapper.builder().build()

/**
 * Reads JSON text into the plain objects (maps, lists, strings, numbers) that the generated client hands to a
 * converter.
 */
fun wireValue(json: String): Any = mapper.readValue(json, Any::class.java)

fun jsonTree(json: String): JsonNode = mapper.readTree(json)

/**
 * The JSON that results when the generated client writes the value returned by a converter.
 */
fun asJsonTree(value: Any): JsonNode = mapper.readTree(mapper.writeValueAsString(value))
