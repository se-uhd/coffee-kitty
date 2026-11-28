package de.seuhd.campuscoffee.api.configuration

import org.springframework.core.MethodParameter
import org.springframework.http.HttpInputMessage
import org.springframework.http.MediaType
import org.springframework.http.converter.HttpMessageConverter
import org.springframework.web.HttpMediaTypeNotSupportedException
import org.springframework.web.bind.annotation.ControllerAdvice
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter
import java.lang.reflect.Type

/**
 * Refuses a request body whose `Content-Type` has a wildcard before a JSON converter reads it, so that the API reads
 * only a body with a concrete media type. Spring refuses a wildcard type and the wildcard subtype `*` itself, but the
 * JSON converters support the subtype `*+json` of `application`, so Spring reads a body with this subtype as JSON.
 * `GlobalExceptionHandler` answers the exception with 415 Unsupported Media Type.
 */
@ControllerAdvice
class ConcreteContentTypeAdvice : RequestBodyAdviceAdapter() {
    override fun supports(
        methodParameter: MethodParameter,
        targetType: Type,
        converterType: Class<out HttpMessageConverter<*>>
    ): Boolean = true

    override fun beforeBodyRead(
        inputMessage: HttpInputMessage,
        parameter: MethodParameter,
        targetType: Type,
        converterType: Class<out HttpMessageConverter<*>>
    ): HttpInputMessage {
        val contentType = inputMessage.headers.contentType
        if (contentType != null && !contentType.isConcrete) {
            throw HttpMediaTypeNotSupportedException(contentType, listOf(MediaType.APPLICATION_JSON), null)
        }
        return inputMessage
    }
}
