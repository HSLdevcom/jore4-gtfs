package fi.hsl.jore4.gtfs.config

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/**
 * Tests that both Hasura settings are required.
 */
class HasuraConfigurationTest {
    private val url = "http://localhost:3201/v1/graphql"

    // Any text will do; a random one cannot be mistaken for a real value.
    private val arbitraryValue = UUID.randomUUID().toString()

    @Test
    fun `configuration with a URL and a secret is created`() {
        val configuration = HasuraConfiguration(url, arbitraryValue)

        assertEquals(url, configuration.url)
        assertEquals(arbitraryValue, configuration.secret)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun `blank URL is rejected and the secret is not in the message`(blank: String) {
        val exception = assertFailsWith<IllegalArgumentException> { HasuraConfiguration(blank, arbitraryValue) }

        assertContains(exception.message.orEmpty(), "hasura.url")
        assertFalse(exception.message.orEmpty().contains(arbitraryValue))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun `blank secret is rejected`(blank: String) {
        val exception = assertFailsWith<IllegalArgumentException> { HasuraConfiguration(url, blank) }

        assertContains(exception.message.orEmpty(), "hasura.secret")
    }
}
