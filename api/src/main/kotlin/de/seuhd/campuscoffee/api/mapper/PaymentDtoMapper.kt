package de.seuhd.campuscoffee.api.mapper

import de.seuhd.campuscoffee.api.dtos.PaymentDto
import de.seuhd.campuscoffee.domain.model.Payment
import org.mapstruct.Mapper
import org.mapstruct.Mapping

/**
 * The MapStruct mapper from a [Payment] to a [PaymentDto]. The mapper converts only in this direction (see
 * [ConsumptionDtoMapper]).
 */
@Mapper(componentModel = "spring")
interface PaymentDtoMapper {
    /**
     * Converts [payment] to a [PaymentDto]. The `@Mapping` copies the login name from the user of the payment.
     *
     * @param payment the payment to convert
     */
    @Mapping(target = "userLoginName", source = "user.loginName")
    fun toDto(payment: Payment): PaymentDto
}
