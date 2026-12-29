package fi.hsl.jore4.gtfs.graphql.converter

import tools.jackson.databind.JsonNode

/**
 * A text in the languages of Jore4. It is the content of the `jsonb` fields whose name ends in `_i18n`.
 *
 * Every language is optional.
 *
 * @param[finnish] The text of the key [FINNISH_KEY]
 * @param[swedish] The text of the key [SWEDISH_KEY], or of [LEGACY_SWEDISH_KEY] when the former is missing
 * @param[english] The text of the key [ENGLISH_KEY]
 */
data class LocalizedString(
    val finnish: String? = null,
    val swedish: String? = null,
    val english: String? = null
) {
    companion object {
        const val FINNISH_KEY = "fi_FI"
        const val SWEDISH_KEY = "sv_FI"
        const val ENGLISH_KEY = "en_US"

        /**
         * The key that the Jore3 importer writes Swedish texts with.
         */
        const val LEGACY_SWEDISH_KEY = "sv_SE"

        /**
         * Reads a localized string from the value of a `jsonb` field.
         *
         * A missing value (null or a JSON null) gives a localized string without texts, and so does a language
         * key that is missing or null. Other keys are ignored.
         *
         * @throws IllegalArgumentException when the value is not a JSON object, or a text is not a string
         */
        fun fromJson(json: JsonNode?): LocalizedString {
            if (json == null || json.isNull) return LocalizedString()
            require(json.isObject) { "A localized string must be a JSON object" }

            return LocalizedString(
                finnish = text(json, FINNISH_KEY),
                swedish = text(json, SWEDISH_KEY) ?: text(json, LEGACY_SWEDISH_KEY),
                english = text(json, ENGLISH_KEY)
            )
        }

        private fun text(
            json: JsonNode,
            key: String
        ): String? {
            val value = json.get(key)
            if (value == null || value.isNull) return null
            require(value.isString) { "The text of the language $key must be a string" }
            return value.stringValue()
        }
    }
}
