package de.seuhd.campuscoffee.api.controller

import de.seuhd.campuscoffee.api.dtos.UserBalanceDto
import de.seuhd.campuscoffee.api.mapper.UserBalanceDtoMapper
import de.seuhd.campuscoffee.api.openapi.UserNotFoundResponse
import de.seuhd.campuscoffee.api.security.CurrentUserProvider
import de.seuhd.campuscoffee.domain.ports.api.PaymentService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

/**
 * The controller under `/api/users/{userId}/balance` that reads the balance of a user. The header `X-Acting-User` of
 * the request contains the login name of the acting user (see [CurrentUserProvider]).
 */
@Tag(name = "Balance", description = "Reading the balance of a user.")
@RestController
// ADR-024 Spring refuses an Accept header without JSON before the function runs
@RequestMapping("/users/{userId}/balance", produces = [MediaType.APPLICATION_JSON_VALUE])
class UserBalanceController(
    private val paymentService: PaymentService,
    private val userBalanceDtoMapper: UserBalanceDtoMapper
) {
    /**
     * Returns the login name and the balance of the user with [userId].
     *
     * @param userId the id of the user
     */
    @Operation(summary = "Get the balance of a user.")
    @ResponseStatus(HttpStatus.OK)
    @UserNotFoundResponse
    @Parameter(
        `in` = ParameterIn.HEADER,
        name = CurrentUserProvider.ACTING_USER_HEADER,
        description = "The login name of the acting user.",
        required = true
    )
    @GetMapping("")
    fun get(
        @Parameter(description = "The id of the user.", required = true)
        @PathVariable userId: UUID
    ): ResponseEntity<UserBalanceDto> = ResponseEntity.ok(userBalanceDtoMapper.toDto(paymentService.getBalance(userId)))
}
