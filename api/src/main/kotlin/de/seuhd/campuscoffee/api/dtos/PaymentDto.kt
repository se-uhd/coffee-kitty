package de.seuhd.campuscoffee.api.dtos

import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDateTime
import java.util.UUID

/**
 * The response body of `POST /api/kitty/deposit`, the stored deposit of the user with [userLoginName]. A payment
 * without a user is a kitty adjustment, which no endpoint returns yet.
 */
data class PaymentDto(
    @field:Schema(description = "The id of the payment.", requiredMode = Schema.RequiredMode.REQUIRED)
    val id: UUID,
    @field:Schema(
        description = "The login name of the user who paid the deposit, or null for a kitty adjustment.",
        requiredMode = Schema.RequiredMode.REQUIRED,
        nullable = true
    )
    val userLoginName: String?,
    @field:Schema(description = "The amount in euro cents.", requiredMode = Schema.RequiredMode.REQUIRED)
    val amountCents: Int,
    @field:Schema(
        description = "The note, or null for a payment without a note.",
        requiredMode = Schema.RequiredMode.REQUIRED,
        nullable = true
    )
    val note: String?,
    @field:Schema(
        description = "When the admin recorded the payment, in UTC.",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val createdAt: LocalDateTime
)
