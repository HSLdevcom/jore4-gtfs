package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LocalizedStringTest {
    private fun read(json: String) = LocalizedString.fromJson(jsonTree(json))

    @Test
    fun `all languages are read`() {
        assertEquals(
            LocalizedString("Maanantai - Torstai", "Måndag - Torsdag", "Monday - Thursday"),
            read("""{"en_US":"Monday - Thursday","fi_FI":"Maanantai - Torstai","sv_FI":"Måndag - Torsdag"}""")
        )
    }

    @Test
    fun `missing and null languages have no text and other keys are ignored`() {
        assertEquals(
            LocalizedString(finnish = "Matala telibussi"),
            read("""{"fi_FI":"Matala telibussi","en_US":null,"de_DE":"Bus"}""")
        )
    }

    @Test
    fun `legacy Swedish key stands in for a missing or null Swedish key`() {
        assertEquals(LocalizedString(swedish = "Hållplats"), read("""{"sv_SE":"Hållplats"}"""))
        assertEquals(LocalizedString(swedish = "Hållplats"), read("""{"sv_FI":null,"sv_SE":"Hållplats"}"""))
    }

    @Test
    fun `Swedish key wins over the legacy one`() {
        assertEquals(LocalizedString(swedish = "Ny"), read("""{"sv_SE":"Gammal","sv_FI":"Ny"}"""))
    }

    @Test
    fun `missing value and JSON null have no texts`() {
        assertEquals(LocalizedString(), LocalizedString.fromJson(null))
        assertEquals(LocalizedString(), read("null"))
    }

    @ParameterizedTest
    @ValueSource(strings = ["\"text\"", "[]", "12", """{"fi_FI":12}""", """{"en_US":{"text":"a"}}"""])
    fun `value that is not an object of texts is rejected`(json: String) {
        assertFailsWith<IllegalArgumentException> { read(json) }
    }
}
