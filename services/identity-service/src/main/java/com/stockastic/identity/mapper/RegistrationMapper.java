package com.stockastic.identity.mapper;

import com.stockastic.identity.dto.response.RegistrationResponse;
import com.stockastic.identity.entity.UserAccountEntity;
import org.springframework.stereotype.Component;

@Component
public class RegistrationMapper {
    public RegistrationResponse toResponse(UserAccountEntity account) {
        return new RegistrationResponse(
                account.getUserId(),
                account.getRole(),
                account.getAccountStatus(),
                account.getKycStatus());
    }
}
