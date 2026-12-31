package de.seuhd.campuscoffee.api.exceptions

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.apache.catalina.connector.ClientAbortException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import java.io.IOException

/**
 * The unit test for the responses of [GlobalExceptionHandler] that no endpoint of Coffee Kitty causes on purpose, such
 * as an `IllegalArgumentException` of an endpoint that reads no body. MockMvc runs the endpoint of the test with the
 * handler. `ConcreteContentTypeAdviceTest` checks the 415 for a body with a wildcard `Content-Type`.
 */
class GlobalExceptionHandlerTest {
    @RestController
    private class ExampleController {
        @GetMapping("/api/failing")
        fun failing(): String = throw IllegalArgumentException("Required value was null.")

        @GetMapping("/api/disconnected")
        fun disconnected(): String = throw ClientAbortException(IOException("Broken pipe"))
    }

    private val mockMvc =
        MockMvcBuilders
            .standaloneSetup(ExampleController())
            .setControllerAdvice(GlobalExceptionHandler())
            .build()

    @Test
    fun `an IllegalArgumentException of an endpoint returns 500`() {
        mockMvc
            .get("/api/failing")
            .andExpect {
                status { isInternalServerError() }
                jsonPath("$.errorCode") { value("InternalServerError") }
            }
    }

    @Test
    fun `an exception of a client that disconnected gets no error body and no log at ERROR`() {
        val rootLogger = LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME) as Logger
        val handlerLogger = LoggerFactory.getLogger(GlobalExceptionHandler::class.java) as Logger
        val appender = ListAppender<ILoggingEvent>().apply { start() }
        rootLogger.addAppender(appender)
        handlerLogger.level = Level.DEBUG
        try {
            mockMvc.get("/api/disconnected").andExpect {
                content { string("") }
            }
        } finally {
            handlerLogger.level = null
            rootLogger.detachAppender(appender)
        }

        assertThat(appender.list.map { it.level }).isNotEmpty.doesNotContain(Level.ERROR)
    }
}
