package de.seuhd.campuscoffee.api.dtos

import io.swagger.v3.oas.annotations.media.Schema

/**
 * The response body of `GET /api/users/{userId}/balance`, with the [loginName] of the user and the balance in euro
 * cents ([balanceCents]).
 */
data class UserBalanceDto(
    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val loginName: String,
    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val balanceCents: Long
)
