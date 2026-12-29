package fi.hsl.jore4.gtfs.graphql.converter

import com.expediagroup.graphql.client.types.GraphQLClientRequest
import com.sun.net.httpserver.HttpServer
import fi.hsl.jore4.gtfs.config.HasuraConfiguration
import fi.hsl.jore4.gtfs.graphql.HasuraClient
import fi.hsl.jore4.gtfs.test.generated.InsertStopRegistryTestData
import fi.hsl.jore4.gtfs.test.generated.InsertTimetableTestData
import fi.hsl.jore4.gtfs.test.generated.LineTestData
import fi.hsl.jore4.gtfs.test.generated.ScalarTypes
import fi.hsl.jore4.gtfs.test.generated.inputs.stop_registry_KeyValuesInput
import fi.hsl.jore4.gtfs.test.generated.scalartypes.stop_registry_KeyValues
import fi.hsl.jore4.gtfs.test.generated.scalartypes.stop_registry_StopPlace
import org.geojson.LineString
import org.geojson.LngLatAlt
import org.geojson.Point
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.math.BigInteger
import java.net.InetAddress
import java.net.InetSocketAddress
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/**
 * Tests that the answer of a query comes out of the client with every custom scalar converted, that the key values
 * of the generated classes can be read as a map, and that the variables of a request go in with every custom
 * scalar converted. A local HTTP server stands in for Hasura, so no containers are needed.
 */
class ScalarConversionInClientTest {
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    private var requestBody: String? = null

    /**
     * Sends the request to a server that answers with the given data, and keeps the body of the request in
     * [requestBody].
     */
    private fun <T : Any> send(
        request: GraphQLClientRequest<T>,
        data: String
    ): T {
        val body = """{"data":$data}""".toByteArray()
        server.createContext("/v1/graphql") { exchange ->
            requestBody = exchange.requestBody.readAllBytes().decodeToString()
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()

        val url = "http://localhost:${server.address.port}/v1/graphql"
        val configuration = HasuraConfiguration(url, UUID.randomUUID().toString())
        return HasuraClient(configuration).sendRequest(request)
    }

    private fun send(data: String): ScalarTypes.Result = send(ScalarTypes(), data)

    private fun sentVariables() = jsonTree(requestBody!!).get("variables")

    @Test
    fun `every scalar of the answer is converted`() {
        val result = send(FULL_ANSWER)

        val route = result.route_route.single()
        assertEquals(UUID.fromString("6781bd06-08cf-489e-a2bb-be9a07b15752"), route.route_id)
        assertEquals(LocalDate.of(2026, 3, 29), route.validity_start)
        assertEquals(1.toShort(), route.variant)
        assertEquals("Reitti", LocalizedString.fromJson(route.name_i18n).finnish)

        val link = result.infrastructure_network_infrastructure_link.single()
        assertEquals(123.456, link.estimated_length_in_metres)
        assertIs<LineString>(link.shape)
        assertIs<Point>(result.service_pattern_scheduled_stop_point.single().measured_location)

        val timetables = result.timetables!!
        val frame = timetables.timetables_vehicle_schedule_vehicle_schedule_frame.single()
        assertEquals(OffsetDateTime.parse("2026-07-01T12:34:56.123456+03:00"), frame.created_at)
        assertEquals(
            DateRange.Between(
                DateRange.Bound(LocalDate.of(2026, 1, 1), true),
                DateRange.Bound(LocalDate.of(2027, 1, 1), false)
            ),
            frame.validity_range
        )
        assertEquals(
            Duration.ofHours(26).plusMinutes(15),
            timetables.timetables_passing_times_timetabled_passing_time.single().passing_time
        )

        val database = result.stops_database!!
        val quay = database.stops_database_quay.single()
        assertEquals(9007199254740993L, quay.id)
        assertEquals(OffsetDateTime.parse("2026-01-15T10:00:00+02:00"), quay.changed)
        assertIs<Point>(quay.centroid)
        assertEquals(BigDecimal("100"), database.stops_database_parking.single().total_capacity)

        val registry = result.stop_registry!!
        val stopPlace = assertIs<stop_registry_StopPlace>(registry.stopPlace!!.single())
        assertEquals(BigDecimal("1.5"), stopPlace.quays!!.single()!!.compassBearing)
        assertEquals(
            mapOf("validityStart" to "1990-01-01"),
            stopPlace.keyValues.toKeyValueMap(stop_registry_KeyValues::key, stop_registry_KeyValues::values)
        )
        val parking = registry.parking!!.single()!!
        assertEquals(BigInteger.valueOf(40), parking.totalCapacity)
        assertEquals(LngLatAlt(24.93, 60.17), parking.geometry!!.coordinates)
        assertEquals(OffsetDateTime.parse("2026-01-15T08:00:00+02:00"), parking.validBetween!!.fromDate)
    }

    @Test
    fun `numeric keeps all its decimals and its scale, and can be null`() {
        val result =
            send(
                answerWithParking(
                    """[{"total_capacity":1234567890.123456789},{"total_capacity":10.50},{"total_capacity":null}]"""
                )
            )

        val capacities = result.stops_database!!.stops_database_parking.map { it.total_capacity }

        assertEquals(BigDecimal("1234567890.123456789"), capacities[0])
        assertEquals(BigDecimal("10.50"), capacities[1])
        assertNull(capacities[2])
    }

    @Test
    fun `variables of a query are written in the forms that Hasura reads`() {
        val lineId = UUID.fromString("6781bd06-08cf-489e-a2bb-be9a07b15752")
        val linkId = UUID.fromString("3f2504e0-4f89-11d3-9a0c-0305e82c3301")
        val variables =
            LineTestData.Variables(
                lineId = lineId,
                label = "label",
                observationDate = LocalDate.of(2026, 3, 29),
                lineIds = UuidArray(listOf(lineId, null)),
                priorities = Int4Array(listOf(10, 20)),
                transportationModes = TextArray(listOf("bus", "a b")),
                typesOfLines = TextArray(emptyList()),
                linkId = linkId,
                point = Point(24.9384, 60.1699, 7.5),
                maxDistance = 12.5
            )

        send(
            LineTestData(variables),
            """
            {
              "route_search_for_lines": [],
              "route_search_for_routes": [],
              "infrastructure_network_find_point_direction_on_link": []
            }
            """
        )

        assertEquals(
            jsonTree(
                """
                {
                  "lineId": "6781bd06-08cf-489e-a2bb-be9a07b15752",
                  "label": "label",
                  "observationDate": "2026-03-29",
                  "lineIds": "{6781bd06-08cf-489e-a2bb-be9a07b15752,NULL}",
                  "priorities": "{10,20}",
                  "transportationModes": "{bus,\"a b\"}",
                  "typesOfLines": "{}",
                  "linkId": "3f2504e0-4f89-11d3-9a0c-0305e82c3301",
                  "point": {"type": "Point", "coordinates": [24.9384, 60.1699, 7.5]},
                  "maxDistance": 12.5
                }
                """
            ),
            sentVariables()
        )
    }

    @Test
    fun `variables of a mutation are written in the forms that Hasura and the stop registry read`() {
        val id = UUID.fromString("6781bd06-08cf-489e-a2bb-be9a07b15752")
        send(
            InsertTimetableTestData(
                InsertTimetableTestData.Variables(
                    frameId = id,
                    serviceId = id,
                    blockId = id,
                    vehicleTypeId = id,
                    vehicleTypeHslId = 7,
                    dayTypeId = id,
                    label = "label",
                    name = jsonTree("""{"fi_FI":"Nimi","sv_FI":null}"""),
                    validityStart = LocalDate.of(2026, 3, 29),
                    validityEnd = LocalDate.of(2026, 10, 25),
                    createdAt = OffsetDateTime.parse("2026-07-01T12:34:56.123456+03:00"),
                    preparingTime = Duration.ofMinutes(15),
                    finishingTime = Duration.ofHours(26).plusSeconds(30)
                )
            ),
            """{"timetables": null}"""
        )

        val timetableVariables = sentVariables()
        assertEquals(7, timetableVariables.get("vehicleTypeHslId").intValue())
        assertEquals(jsonTree("""{"fi_FI":"Nimi","sv_FI":null}"""), timetableVariables.get("name"))
        assertEquals("2026-07-01T09:34:56.123456Z", timetableVariables.get("createdAt").stringValue())
        assertEquals(Duration.ofMinutes(15), Duration.parse(timetableVariables.get("preparingTime").stringValue()))
        assertEquals(
            Duration.ofHours(26).plusSeconds(30),
            Duration.parse(timetableVariables.get("finishingTime").stringValue())
        )
    }

    @Test
    fun `variables of a stop registry mutation are written in the forms that the stop registry reads`() {
        send(
            InsertStopRegistryTestData(
                InsertStopRegistryTestData.Variables(
                    name = "name",
                    keyValues = mapOf("priority" to "10").toKeyValueList(::stop_registry_KeyValuesInput),
                    quayKeyValues = emptyList(),
                    coordinates = LngLatAlt(25.0, 60.1699),
                    validFrom = OffsetDateTime.parse("2026-01-15T08:00:00.123+02:00"),
                    compassBearing = BigDecimal("123.456"),
                    seats = BigInteger("12345678901234567")
                )
            ),
            """{"stop_registry": null}"""
        )

        assertEquals(
            // The numbers are compared as texts, so that 25.0 is not taken for 25.
            """{"name":"name","keyValues":[{"key":"priority","values":["10"]}],"quayKeyValues":[],""" +
                """"coordinates":[25.0,60.1699],"validFrom":"2026-01-15T06:00:00.123Z",""" +
                """"compassBearing":123.456,"seats":12345678901234567}""",
            sentVariables().toString()
        )
    }

    private fun answerWithParking(parking: String) =
        """
        {
          "route_route": [],
          "infrastructure_network_infrastructure_link": [],
          "service_pattern_scheduled_stop_point": [],
          "stops_database": {"stops_database_quay": [], "stops_database_parking": $parking}
        }
        """

    private companion object {
        const val POINT = """{"type":"Point","coordinates":[24.9384,60.1699]}"""

        const val FULL_ANSWER = """
        {
          "route_route": [{
            "route_id": "6781bd06-08cf-489e-a2bb-be9a07b15752",
            "validity_start": "2026-03-29",
            "variant": 1,
            "name_i18n": {"fi_FI": "Reitti"}
          }],
          "infrastructure_network_infrastructure_link": [{
            "estimated_length_in_metres": 123.456,
            "shape": {"type":"LineString","coordinates":[[24.9384,60.1699],[24.9414,60.1719]]}
          }],
          "service_pattern_scheduled_stop_point": [{"measured_location": $POINT}],
          "timetables": {
            "timetables_vehicle_schedule_vehicle_schedule_frame": [{
              "created_at": "2026-07-01T09:34:56.123456+00:00",
              "validity_range": "[2026-01-01,2027-01-01)"
            }],
            "timetables_passing_times_timetabled_passing_time": [{"passing_time": "PT26H15M"}]
          },
          "stops_database": {
            "stops_database_quay": [{
              "id": 9007199254740993,
              "changed": "2026-01-15T08:00:00",
              "centroid": $POINT
            }],
            "stops_database_parking": [{"total_capacity": 100}]
          },
          "stop_registry": {
            "stopPlace": [{
              "__typename": "stop_registry_StopPlace",
              "keyValues": [
                {"key": "validityStart", "values": ["1990-01-01"]},
                {"key": "imported-id", "values": []}
              ],
              "quays": [{"compassBearing": 1.5}]
            }],
            "parking": [{
              "totalCapacity": 40,
              "geometry": {"coordinates": [24.93,60.17]},
              "validBetween": {"fromDate": "2026-01-15T07:00:00.000+0100"}
            }]
          }
        }
        """
    }
}
