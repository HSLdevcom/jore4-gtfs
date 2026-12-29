package fi.hsl.jore4.gtfs.graphql

import fi.hsl.jore4.gtfs.config.HasuraConfiguration
import fi.hsl.jore4.gtfs.graphql.converter.DateRange
import fi.hsl.jore4.gtfs.graphql.converter.Int4Array
import fi.hsl.jore4.gtfs.graphql.converter.LocalizedString
import fi.hsl.jore4.gtfs.graphql.converter.TextArray
import fi.hsl.jore4.gtfs.graphql.converter.UuidArray
import fi.hsl.jore4.gtfs.graphql.converter.toKeyValueList
import fi.hsl.jore4.gtfs.graphql.converter.toKeyValueMap
import fi.hsl.jore4.gtfs.test.generated.DeleteLineTestData
import fi.hsl.jore4.gtfs.test.generated.DeleteStopRegistryTestData
import fi.hsl.jore4.gtfs.test.generated.DeleteTimetableTestData
import fi.hsl.jore4.gtfs.test.generated.InsertLineTestData
import fi.hsl.jore4.gtfs.test.generated.InsertStopRegistryTestData
import fi.hsl.jore4.gtfs.test.generated.InsertTimetableTestData
import fi.hsl.jore4.gtfs.test.generated.LineTestData
import fi.hsl.jore4.gtfs.test.generated.RouteCount
import fi.hsl.jore4.gtfs.test.generated.ScalarTypes
import fi.hsl.jore4.gtfs.test.generated.StopDatabaseTestData
import fi.hsl.jore4.gtfs.test.generated.StopRegistryTestData
import fi.hsl.jore4.gtfs.test.generated.StopRegistryTestDataIds
import fi.hsl.jore4.gtfs.test.generated.TimetableDayTypes
import fi.hsl.jore4.gtfs.test.generated.TimetableTestData
import fi.hsl.jore4.gtfs.test.generated.inputs.stop_registry_KeyValuesInput
import fi.hsl.jore4.gtfs.test.generated.stopregistrytestdata.stop_registry_KeyValues
import fi.hsl.jore4.gtfs.test.generated.stopregistrytestdata.stop_registry_StopPlace
import org.geojson.LngLatAlt
import org.geojson.Point
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.math.BigInteger
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Sends requests to the Hasura of the local development stack. Run with `mvn verify -Pall-tests` while the
 * containers of `./development.sh start:deps` are up.
 *
 * The tests need no data in the database: they insert their own rows with mutations, read them back and compare
 * them with what was inserted. They also pass in a database that has other data, which they neither change nor
 * delete.
 *
 * The inserted rows are drafts and have [TEST_DATA_NAME] in their names. The rows of a test are found by
 * identifiers and a name that are made up for that test alone, and they are deleted after the test, also when it
 * fails. If a test run is killed, its rows stay and can be found by the name. The stop registry does not give
 * back the identifier numbers of a deleted stop place, so they stay used.
 */
@Tag("integration")
@SpringBootTest
class HasuraClientIntegrationTest
    @Autowired
    constructor(
        private val client: HasuraClient,
        private val configuration: HasuraConfiguration
    ) {
        private val lineId = UUID.randomUUID()
        private val frameId = UUID.randomUUID()
        private val serviceId = UUID.randomUUID()
        private val blockId = UUID.randomUUID()
        private val vehicleTypeId = UUID.randomUUID()

        /**
         * The name of the rows of this test. No other row has it, so it also finds the rows whose identifier
         * comes from the stop registry.
         */
        private val testDataName = "$TEST_DATA_NAME ${UUID.randomUUID()}"
        private val label = "GTFS-IT-${lineId.toString().take(8)}"
        private val name: JsonNode =
            JSON
                .createObjectNode()
                .put(LocalizedString.FINNISH_KEY, testDataName)
                .put(LocalizedString.SWEDISH_KEY, "$testDataName (sv)")

        @AfterEach
        fun deleteTestData() {
            val failures =
                listOf(::deleteLineTestData, ::deleteTimetableTestData, ::deleteStopRegistryTestData)
                    .mapNotNull { delete -> runCatching(delete).exceptionOrNull() }

            failures.firstOrNull()?.let { throw it }
        }

        private fun deleteLineTestData() {
            client.sendRequest(DeleteLineTestData(DeleteLineTestData.Variables(lineId)))
        }

        private fun deleteTimetableTestData() {
            client.sendRequest(
                DeleteTimetableTestData(
                    DeleteTimetableTestData.Variables(frameId, serviceId, blockId, vehicleTypeId)
                )
            )
        }

        private fun deleteStopRegistryTestData() {
            client
                .sendRequest(StopRegistryTestDataIds(StopRegistryTestDataIds.Variables(testDataName)))
                .stops_database
                ?.stops_database_stop_place
                .orEmpty()
                .mapNotNull { it.netex_id }
                .forEach { client.sendRequest(DeleteStopRegistryTestData(DeleteStopRegistryTestData.Variables(it))) }
        }

        @Test
        fun `route count query returns a count`() {
            val result = client.sendRequest(RouteCount())
            val count = result.route_route_aggregate.aggregate?.count

            assertNotNull(count)
            assertTrue(count >= 0)
        }

        @Test
        fun `wrong admin secret is reported without the secret in the message`() {
            val wrongValue = UUID.randomUUID().toString()
            val rejectedClient = HasuraClient(HasuraConfiguration(configuration.url, wrongValue))

            val exception =
                assertFailsWith<HasuraRequestException> { rejectedClient.sendRequest(RouteCount()) }

            assertTrue(exception.errorMessages.isNotEmpty())
            assertFalse(exception.message.orEmpty().contains(wrongValue))
        }

        @Test
        fun `rows that are already in the database are read with every custom scalar converted`() {
            assertNotNull(client.sendRequest(ScalarTypes()).stop_registry)
        }

        @Test
        fun `line is read back as it was inserted, and found with array arguments`() {
            val validityStart = LocalDate.of(2026, 3, 29)
            val validityEnd = LocalDate.of(2026, 10, 25)

            client.sendRequest(
                InsertLineTestData(
                    InsertLineTestData.Variables(
                        lineId = lineId,
                        label = label,
                        name = name,
                        validityStart = validityStart,
                        validityEnd = validityEnd
                    )
                )
            )

            val result =
                client.sendRequest(
                    LineTestData(
                        LineTestData.Variables(
                            lineId = lineId,
                            label = label,
                            observationDate = validityStart,
                            lineIds = UuidArray(listOf(lineId)),
                            priorities = Int4Array(listOf(DRAFT_PRIORITY)),
                            transportationModes = TextArray(listOf("bus", "tram")),
                            typesOfLines = TextArray(listOf("stopping_bus_service")),
                            // No link has this identifier.
                            linkId = UUID.randomUUID(),
                            point = Point(24.9384, 60.1699, 7.5),
                            maxDistance = 12.5
                        )
                    )
                )

            // uuid, date and jsonb
            val line = assertNotNull(result.route_line_by_pk)
            assertEquals(lineId, line.line_id)
            assertEquals(label, line.label)
            assertEquals(name, line.name_i18n)
            assertEquals(testDataName, LocalizedString.fromJson(line.name_i18n).finnish)
            assertEquals("$testDataName (sv)", LocalizedString.fromJson(line.name_i18n).swedish)
            assertEquals(validityStart, line.validity_start)
            assertEquals(validityEnd, line.validity_end)

            // _int4 and _text as arguments
            val foundLine = result.route_search_for_lines.single()
            assertEquals(lineId, foundLine.line_id)
            assertEquals(validityStart, foundLine.line_validity_start)

            // _uuid, geography and float8 as arguments: Hasura accepts them, and there is nothing to find
            assertEquals(emptyList(), result.route_search_for_routes)
            assertEquals(emptyList(), result.infrastructure_network_find_point_direction_on_link)
        }

        @Test
        fun `vehicle schedule frame, block and vehicle type are read back as they were inserted`() {
            val validityStart = LocalDate.of(2026, 3, 29)
            val validityEnd = LocalDate.of(2026, 10, 25)
            val createdAt = OffsetDateTime.parse("2026-07-01T12:34:56.123456+03:00")
            val preparingTime = Duration.ofMinutes(15)
            val finishingTime = Duration.ofHours(26).plusMinutes(5).plusSeconds(30)
            // A vehicle type must have a number that no other vehicle type has. The real ones have small numbers.
            val vehicleTypeHslId = Random.nextInt(20_000, Short.MAX_VALUE.toInt()).toShort()
            val dayTypeId =
                assertNotNull(client.sendRequest(TimetableDayTypes()).timetables)
                    .timetables_service_calendar_day_type
                    .single()
                    .day_type_id

            client.sendRequest(
                InsertTimetableTestData(
                    InsertTimetableTestData.Variables(
                        frameId = frameId,
                        serviceId = serviceId,
                        blockId = blockId,
                        vehicleTypeId = vehicleTypeId,
                        vehicleTypeHslId = vehicleTypeHslId,
                        dayTypeId = dayTypeId,
                        label = label,
                        name = name,
                        validityStart = validityStart,
                        validityEnd = validityEnd,
                        createdAt = createdAt,
                        preparingTime = preparingTime,
                        finishingTime = finishingTime
                    )
                )
            )

            val frame =
                assertNotNull(
                    client
                        .sendRequest(TimetableTestData(TimetableTestData.Variables(frameId)))
                        .timetables
                        ?.timetables_vehicle_schedule_vehicle_schedule_frame_by_pk
                )

            // uuid, jsonb and date
            assertEquals(frameId, frame.vehicle_schedule_frame_id)
            assertEquals(label, frame.label)
            assertEquals(name, frame.name_i18n)
            assertEquals(validityStart, frame.validity_start)
            assertEquals(validityEnd, frame.validity_end)

            // daterange: PostgreSQL gives the last day as the exclusive day after it
            assertEquals(
                DateRange.Between(
                    DateRange.Bound(validityStart, inclusive = true),
                    DateRange.Bound(validityEnd.plusDays(1), inclusive = false)
                ),
                frame.validity_range
            )

            // timestamptz
            assertEquals(createdAt, frame.created_at)

            // interval
            val service = frame.vehicle_services.single()
            assertEquals(serviceId, service.vehicle_service_id)
            assertEquals(dayTypeId, service.day_type_id)
            val block = service.blocks.single()
            assertEquals(blockId, block.block_id)
            assertEquals(preparingTime, block.preparing_time)
            assertEquals(finishingTime, block.finishing_time)

            // smallint
            assertEquals(vehicleTypeId, block.vehicle_type?.vehicle_type_id)
            assertEquals(vehicleTypeHslId, block.vehicle_type?.hsl_id)
        }

        @Test
        fun `stop place and quay are read back as they were created`() {
            val keyValues =
                mapOf("validityStart" to "2026-03-29", "validityEnd" to "2026-10-25", "testData" to testDataName)
            val quayKeyValues =
                keyValues +
                    mapOf("priority" to "$DRAFT_PRIORITY", "stopState" to "OutOfOperation", "functionalArea" to "40.5")
            val coordinates = LngLatAlt(24.9384, 60.1699)
            val validFrom = OffsetDateTime.parse("2026-01-15T08:00:00.123+02:00")
            val compassBearing = BigDecimal("123.456")
            val seats = BigInteger("12345678901234567")

            val stopPlaceId =
                client
                    .sendRequest(
                        InsertStopRegistryTestData(
                            InsertStopRegistryTestData.Variables(
                                name = testDataName,
                                keyValues = keyValues.toKeyValueList(::stop_registry_KeyValuesInput),
                                quayKeyValues = quayKeyValues.toKeyValueList(::stop_registry_KeyValuesInput),
                                coordinates = coordinates,
                                validFrom = validFrom,
                                compassBearing = compassBearing,
                                seats = seats
                            )
                        )
                    ).stop_registry
                    ?.mutateStopPlace
                    ?.single()
                    ?.id
            assertNotNull(stopPlaceId)

            val stopPlace =
                assertIs<stop_registry_StopPlace>(
                    client
                        .sendRequest(StopRegistryTestData(StopRegistryTestData.Variables(stopPlaceId)))
                        .stop_registry
                        ?.stopPlace
                        ?.single()
                )

            // keyValues, stop_registry_Coordinates and stop_registry_DateTime
            assertEquals(stopPlaceId, stopPlace.id)
            assertEquals(
                keyValues,
                stopPlace.keyValues.toKeyValueMap(stop_registry_KeyValues::key, stop_registry_KeyValues::values)
            )
            assertEquals(coordinates, stopPlace.geometry?.coordinates)
            assertEquals(validFrom, stopPlace.validBetween?.fromDate)
            assertNull(stopPlace.validBetween?.toDate)

            // stop_registry_BigDecimal and stop_registry_BigInteger
            val quay = assertNotNull(stopPlace.quays?.single())
            assertEquals(
                quayKeyValues,
                quay.keyValues.toKeyValueMap(stop_registry_KeyValues::key, stop_registry_KeyValues::values)
            )
            assertEquals(coordinates, quay.geometry?.coordinates)
            assertEquals(0, compassBearing.compareTo(quay.compassBearing))
            val shelter = assertNotNull(quay.placeEquipments?.shelterEquipment?.single())
            assertEquals(seats, shelter.seats)

            val database =
                assertNotNull(
                    client
                        .sendRequest(
                            StopDatabaseTestData(
                                StopDatabaseTestData.Variables(
                                    name = testDataName,
                                    quayId = assertNotNull(quay.id),
                                    shelterId = assertNotNull(shelter.id)
                                )
                            )
                        ).stops_database
                )

            // bigint, timestamp and geometry
            val row = database.stops_database_stop_place.single()
            assertEquals(stopPlaceId, row.netex_id)
            assertEquals(1L, row.version)
            assertEquals(validFrom, row.from_date)
            assertEquals(coordinates, assertIs<Point>(row.centroid).coordinates)

            // date and float8, which the database reads from the key values of the quay
            val quayRow = database.stops_database_quay_newest_version.single()
            assertEquals(LocalDate.of(2026, 3, 29), quayRow.validity_start)
            assertEquals(40.5, quayRow.functional_area)

            // numeric
            val shelterRow = database.stops_database_installed_equipment_version_structure.single()
            assertEquals(0, BigDecimal(seats).compareTo(shelterRow.seats))
        }

        private companion object {
            /**
             * Is in the name of every row that the tests insert.
             */
            const val TEST_DATA_NAME = "jore4-gtfs integration test data"

            /**
             * The priority of a draft in Jore4. A draft is not in use, and it may overlap other rows.
             */
            const val DRAFT_PRIORITY = 30

            val JSON: JsonMapper = JsonMapper.builder().build()
        }
    }
