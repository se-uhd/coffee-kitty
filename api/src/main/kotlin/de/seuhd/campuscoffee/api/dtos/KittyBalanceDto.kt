package de.seuhd.campuscoffee.api.dtos

import io.swagger.v3.oas.annotations.media.Schema

/** The response body of `GET /api/kitty/balance`, with the kitty balance in euro cents ([balanceCents]). */
data class KittyBalanceDto(
    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val balanceCents: Long
)
