package de.seuhd.campuscoffee.api.controller

import de.seuhd.campuscoffee.api.dtos.DepositRequestDto
import de.seuhd.campuscoffee.api.dtos.KittyBalanceDto
import de.seuhd.campuscoffee.api.dtos.PaymentDto
import de.seuhd.campuscoffee.api.mapper.PaymentDtoMapper
import de.seuhd.campuscoffee.api.openapi.NotAdminResponse
import de.seuhd.campuscoffee.api.security.CurrentUserProvider
import de.seuhd.campuscoffee.domain.ports.api.PaymentService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiRequestBody

/**
 * The controller under `/api/kitty` that records deposits and reads the kitty balance. Only an admin may record a
 * deposit. The header `X-Acting-User` of each request contains the login name of the acting user (see
 * [CurrentUserProvider]).
 */
@Tag(name = "Kitty", description = "Recording a deposit (admin) and reading the kitty balance.")
@RestController
// ADR-024 Spring refuses an Accept header without JSON before the function runs
@RequestMapping("/kitty", produces = [MediaType.APPLICATION_JSON_VALUE])
class KittyController(
    private val paymentService: PaymentService,
    private val paymentDtoMapper: PaymentDtoMapper,
    private val currentUserProvider: CurrentUserProvider
) {
    /**
     * Records the deposit in [dto] (FR-4 and FR-10) and returns it with 201 Created. The response has no `Location`
     * header, because no endpoint reads a single deposit. The coffee app of SE@UHD has the same HTTP method and path.
     *
     * @param dto the request body with the user, the amount, and the note
     */
    @Operation(summary = "Record a deposit of a user (admin).")
    @ResponseStatus(HttpStatus.CREATED)
    @NotAdminResponse
    @ApiResponse(responseCode = "404", description = "No user has the id in the request body.")
    @Parameter(
        `in` = ParameterIn.HEADER,
        name = CurrentUserProvider.ACTING_USER_HEADER,
        description = "The login name of the acting user, who has to be an admin.",
        required = true
    )
    @PostMapping("/deposit")
    fun recordDeposit(
        @ApiRequestBody(
            description = "The user, the amount in euro cents, and an optional note.",
            required = true
        )
        @RequestBody dto: DepositRequestDto
    ): ResponseEntity<PaymentDto> {
        val deposit =
            paymentService.recordDeposit(dto.userId, dto.amountCents, dto.note, currentUserProvider.currentUser())
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentDtoMapper.toDto(deposit))
    }

    /** Returns the kitty balance. */
    @Operation(summary = "Get the kitty balance.")
    @ResponseStatus(HttpStatus.OK)
    @Parameter(
        `in` = ParameterIn.HEADER,
        name = CurrentUserProvider.ACTING_USER_HEADER,
        description = "The login name of the acting user.",
        required = true
    )
    @GetMapping("/balance")
    fun getBalance(): ResponseEntity<KittyBalanceDto> =
        ResponseEntity.ok(KittyBalanceDto(paymentService.getKittyBalanceCents()))
}
