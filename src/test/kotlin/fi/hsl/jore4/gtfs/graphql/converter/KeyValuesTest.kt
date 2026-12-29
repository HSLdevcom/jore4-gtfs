package fi.hsl.jore4.gtfs.graphql.converter

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class KeyValuesTest {
    /**
     * Has the form of the classes that the client generates for `stop_registry_KeyValues`.
     */
    private data class Entry(
        val key: String? = null,
        val values: List<String?>? = null
    )

    private fun List<Entry?>?.toMap() = toKeyValueMap(Entry::key, Entry::values)

    @Test
    fun `each key is mapped to its value`() {
        val entries = listOf(Entry("priority", listOf("10")), Entry("streetAddress", listOf("Mariankatu")))

        assertEquals(mapOf("priority" to "10", "streetAddress" to "Mariankatu"), entries.toMap())
    }

    @Test
    fun `first value is taken when a key has many`() {
        assertEquals(mapOf("key" to "first"), listOf(Entry("key", listOf("first", "second"))).toMap())
    }

    @Test
    fun `key without a value is left out`() {
        val entries =
            listOf(
                Entry("imported-id", emptyList()),
                Entry("noList", null),
                Entry("nullValue", listOf(null, "second")),
                Entry("priority", listOf("10"))
            )

        assertEquals(mapOf("priority" to "10"), entries.toMap())
    }

    @Test
    fun `null entry and null key are left out`() {
        val entries = listOf(null, Entry(null, listOf("x")), Entry("priority", listOf("10")))

        assertEquals(mapOf("priority" to "10"), entries.toMap())
    }

    @Test
    fun `last entry is used when a key is repeated`() {
        assertEquals(mapOf("key" to "b"), listOf(Entry("key", listOf("a")), Entry("key", listOf("b"))).toMap())
    }

    @Test
    fun `missing and empty list give an empty map`() {
        assertEquals(emptyMap(), (null as List<Entry?>?).toMap())
        assertEquals(emptyMap(), emptyList<Entry?>().toMap())
    }

    @Test
    fun `map is turned into a list with one value for each key`() {
        val entries = mapOf("priority" to "10", "streetAddress" to "Mariankatu").toKeyValueList(::Entry)

        assertEquals(listOf(Entry("priority", listOf("10")), Entry("streetAddress", listOf("Mariankatu"))), entries)
        assertEquals(mapOf("priority" to "10", "streetAddress" to "Mariankatu"), entries.toMap())
    }
}
