package de.seuhd.campuscoffee.api.dtos

import de.seuhd.campuscoffee.domain.model.Payment
import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

/**
 * The request body of `POST /api/kitty/deposit`, with which an admin records that the user with [userId] paid
 * [amountCents] euro cents into the kitty, with an optional [note] (FR-4). The coffee app of SE@UHD has a DTO with the
 * same name and the same fields. Neither [userId] nor [amountCents] is nullable, so Jackson rejects a body without one
 * of them (ADR-008). `PaymentService.recordDeposit` checks the values, and the `@Schema` annotations only document
 * their limits (ADR-009).
 */
data class DepositRequestDto(
    @field:Schema(description = "The id of the user who paid the deposit.", requiredMode = Schema.RequiredMode.REQUIRED)
    val userId: UUID,
    @field:Schema(
        description = "The amount of the deposit in euro cents.",
        minimum = Payment.MIN_DEPOSIT_CENTS.toString(),
        maximum = Payment.MAX_DEPOSIT_CENTS.toString(),
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val amountCents: Int,
    @field:Schema(
        description = "The note. The app stores a missing or blank note as null.",
        maxLength = Payment.MAX_NOTE_LENGTH
    )
    val note: String? = null
)
