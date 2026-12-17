package com.paylink.backend.features.wallet.api.mapper;

import com.paylink.backend.features.wallet.api.dto.LedgerEntryResponse;
import com.paylink.backend.features.wallet.api.dto.WalletResponse;
import com.paylink.backend.features.wallet.domain.LedgerEntry;
import com.paylink.backend.features.wallet.domain.Wallet;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface WalletResponseMapper {
    @Mapping(target = "currency", expression = "java(wallet.getCurrency().getCurrencyCode())")
    @Mapping(target = "availableBalance", expression = "java(wallet.getAvailableBalance())")
    @Mapping(target = "heldBalance", expression = "java(wallet.getHeldBalance())")
    WalletResponse toResponse(Wallet wallet);
    LedgerEntryResponse toResponse(LedgerEntry entry);
}
