package fi.hsl.jore4.gtfs.graphql

import fi.hsl.jore4.gtfs.config.HasuraConfiguration
import fi.hsl.jore4.gtfs.generated.RouteCount
import fi.hsl.jore4.gtfs.generated.ScalarTypes
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.util.UUID
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Sends queries to the Hasura of the local development stack. Run with `mvn clean verify -Pall-tests` while the
 * containers of `./development.sh start:deps` are up. The tests only read.
 */
@Tag("integration")
@SpringBootTest
class HasuraClientIntegrationTest
    @Autowired
    constructor(
        private val client: HasuraClient,
        private val configuration: HasuraConfiguration
    ) {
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
        fun `query with every custom scalar is answered without errors`() {
            assertNotNull(client.sendRequest(ScalarTypes()).stop_registry)
        }
    }
