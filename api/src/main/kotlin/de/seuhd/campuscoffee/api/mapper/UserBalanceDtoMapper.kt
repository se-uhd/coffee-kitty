package de.seuhd.campuscoffee.api.mapper

import de.seuhd.campuscoffee.api.dtos.UserBalanceDto
import de.seuhd.campuscoffee.domain.model.UserBalance
import org.mapstruct.Mapper
import org.mapstruct.Mapping

/**
 * The MapStruct mapper from a [UserBalance] to a [UserBalanceDto]. The mapper converts only in this direction (see
 * [ConsumptionDtoMapper]).
 */
@Mapper(componentModel = "spring")
interface UserBalanceDtoMapper {
    /**
     * Converts [balance] to a [UserBalanceDto]. The `@Mapping` copies the login name from the user of the balance.
     *
     * @param balance the balance to convert
     */
    @Mapping(target = "loginName", source = "user.loginName")
    fun toDto(balance: UserBalance): UserBalanceDto
}
