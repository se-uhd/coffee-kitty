package de.seuhd.campuscoffee.api.configuration

import de.seuhd.campuscoffee.api.exceptions.GlobalExceptionHandler
import org.junit.jupiter.api.Test
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

/**
 * The unit test of [ConcreteContentTypeAdvice] with [GlobalExceptionHandler]. MockMvc runs an endpoint of the test that
 * reads a JSON body. `ErrorResponseSystemTests` checks the 415 for the other forms of a wildcard `Content-Type`.
 */
class ConcreteContentTypeAdviceTest {
    @RestController
    private class ExampleController {
        @PostMapping("/api/names")
        fun name(
            @RequestBody body: Map<String, String>
        ): String = body.getValue("name")
    }

    private val mockMvc =
        MockMvcBuilders
            .standaloneSetup(ExampleController())
            .setControllerAdvice(GlobalExceptionHandler(), ConcreteContentTypeAdvice())
            .build()

    @Test
    fun `posting a body with the wildcard subtype of JSON returns 415 Unsupported Media Type`() {
        mockMvc
            .post("/api/names") {
                header(HttpHeaders.CONTENT_TYPE, "application/*+json")
                content = """{"name":"Ada"}"""
            }.andExpect {
                status { isUnsupportedMediaType() }
                jsonPath("$.errorCode") { value("UnsupportedMediaType") }
            }
    }

    @Test
    fun `posting a body with the Content-Type of JSON returns the value that the endpoint read`() {
        mockMvc
            .post("/api/names") {
                header(HttpHeaders.CONTENT_TYPE, "application/json")
                content = """{"name":"Ada"}"""
            }.andExpect {
                status { isOk() }
                content { string("Ada") }
            }
    }
}
