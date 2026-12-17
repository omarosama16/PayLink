package com.paylink.backend.features.paymentprocessing.api.mapper;

import com.paylink.backend.features.paymentprocessing.api.dto.PaymentResponse;
import com.paylink.backend.features.paymentprocessing.api.dto.PaymentTransitionResponse;
import com.paylink.backend.features.paymentprocessing.domain.Payment;
import com.paylink.backend.features.paymentprocessing.domain.PaymentTransition;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentResponseMapper {
    @org.mapstruct.Mapping(target = "state", source = "currentState")
    @org.mapstruct.Mapping(target = "history", source = "transitions")
    PaymentResponse toResponse(Payment payment);
    PaymentTransitionResponse toResponse(PaymentTransition transition);
}
