package fi.hsl.jore4.gtfs

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

/**
 * Tests the actuator endpoints served over HTTP, with the whole application context started.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HealthEndpointTest
    @Autowired
    constructor(
        private val mockMvc: MockMvc
    ) {
        @Test
        fun `health endpoint returns 200 and status UP`() {
            mockMvc
                .perform(get("/actuator/health"))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.status").value("UP"))
        }

        @Test
        fun `env endpoint is not served`() {
            mockMvc
                .perform(get("/actuator/env"))
                .andExpect(status().isNotFound)
        }
    }
