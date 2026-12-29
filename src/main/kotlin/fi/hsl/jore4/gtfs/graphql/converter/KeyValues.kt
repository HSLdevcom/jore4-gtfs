package fi.hsl.jore4.gtfs.graphql.converter

/**
 * Turns the `keyValues` list of a stop registry object into a map from each key to its value.
 *
 * In the stop registry a key can have many values, but Jore4 gives every key one value. So the first value of a
 * key is taken and the others are left out. A key without a value is left out, and so is an entry or a key that is
 * null. If a key is in the list more than once, its last entry is used.
 *
 * `keyValues` is an object type of the GraphQL schema, not a scalar, so the generated client cannot convert it by
 * itself, and it generates a class of its own for the entries in every query. That is why the two fields of the
 * entry class are given as arguments:
 *
 * ```
 * val keyValues = quay.keyValues.toKeyValueMap(stop_registry_KeyValues::key, stop_registry_KeyValues::values)
 * ```
 *
 * @param[key] Reads the key of an entry
 * @param[values] Reads the values of an entry
 */
fun <T : Any> Iterable<T?>?.toKeyValueMap(
    key: (T) -> String?,
    values: (T) -> List<String?>?
): Map<String, String> =
    (this ?: emptyList())
        .filterNotNull()
        .mapNotNull { entry ->
            val entryKey = key(entry)
            val firstValue = values(entry)?.firstOrNull()
            if (entryKey == null || firstValue == null) null else entryKey to firstValue
        }.toMap()

/**
 * Turns a map into a `keyValues` list for a stop registry mutation: one entry for each key, with the value as the
 * only value of the key. This is the opposite of [toKeyValueMap].
 *
 * ```
 * val keyValues = mapOf("priority" to "10").toKeyValueList(::stop_registry_KeyValuesInput)
 * ```
 *
 * @param[createEntry] Creates an entry from a key and its values, usually the constructor of the generated class
 * `stop_registry_KeyValuesInput`
 */
fun <T : Any> Map<String, String>.toKeyValueList(createEntry: (key: String, values: List<String>) -> T): List<T> =
    map { (key, value) -> createEntry(key, listOf(value)) }
