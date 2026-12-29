package fi.hsl.jore4.gtfs

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

fun main(args: Array<String>) {
    runApplication<GtfsApplication>(*args)
}

/**
 * Spring boot application definition.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
class GtfsApplication
