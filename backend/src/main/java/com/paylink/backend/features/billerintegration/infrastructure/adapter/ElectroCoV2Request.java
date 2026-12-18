package com.paylink.backend.features.billerintegration.infrastructure.adapter;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ElectroCoV2Request(
    @JsonProperty("payment_reference") String paymentReference,
    @JsonProperty("account_id") String accountId,
    @JsonProperty("amount_piasters") Long amountPiasters,
    @JsonProperty("request_signature") String requestSignature
) {}
