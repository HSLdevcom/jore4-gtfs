package fi.hsl.jore4.gtfs.graphql.converter

import com.sun.net.httpserver.HttpServer
import fi.hsl.jore4.gtfs.config.HasuraConfiguration
import fi.hsl.jore4.gtfs.generated.ScalarTypes
import fi.hsl.jore4.gtfs.generated.scalartypes.stop_registry_StopPlace
import fi.hsl.jore4.gtfs.graphql.HasuraClient
import org.geojson.LineString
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
 * Tests that the answer of a query comes out of the client with every custom scalar converted. A local HTTP
 * server stands in for Hasura, so no containers are needed.
 */
class ScalarConversionInClientTest {
    private val server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    private fun send(data: String): ScalarTypes.Result {
        val body = """{"data":$data}""".toByteArray()
        server.createContext("/v1/graphql") { exchange ->
            exchange.requestBody.readAllBytes()
            exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
            exchange.sendResponseHeaders(200, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()

        val url = "http://localhost:${server.address.port}/v1/graphql"
        val configuration = HasuraConfiguration(url, UUID.randomUUID().toString())
        return HasuraClient(configuration).sendRequest(ScalarTypes())
    }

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
        assertEquals(OffsetDateTime.parse("2026-01-15T08:00:00+02:00"), quay.changed)
        assertIs<Point>(quay.centroid)
        assertEquals(BigDecimal("100"), database.stops_database_parking.single().total_capacity)

        val registry = result.stop_registry!!
        val stopPlace = assertIs<stop_registry_StopPlace>(registry.stopPlace!!.single())
        assertEquals(BigDecimal("1.5"), stopPlace.quays!!.single()!!.compassBearing)
        val parking = registry.parking!!.single()!!
        assertEquals(BigInteger.valueOf(40), parking.totalCapacity)
        val position = StopRegistryPosition(24.93, 60.17)
        assertEquals(
            jsonTree("[24.93,60.17]"),
            asJsonTree(StopRegistryCoordinatesScalarConverter().toJson(parking.geometry!!.coordinates!!))
        )
        assertEquals(listOf(position), parking.geometry!!.legacyCoordinates!!.positions)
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
            "stopPlace": [{"__typename": "stop_registry_StopPlace", "quays": [{"compassBearing": 1.5}]}],
            "parking": [{
              "totalCapacity": 40,
              "geometry": {"coordinates": [24.93,60.17], "legacyCoordinates": [[24.93,60.17]]},
              "validBetween": {"fromDate": "2026-01-15T07:00:00.000+0100"}
            }]
          }
        }
        """
    }
}
