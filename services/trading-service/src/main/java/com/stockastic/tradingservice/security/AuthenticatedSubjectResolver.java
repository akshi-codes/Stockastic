package com.stockastic.tradingservice.security;

import com.stockastic.tradingservice.eligibility.AuthenticatedSubject;

@FunctionalInterface
public interface AuthenticatedSubjectResolver {
    AuthenticatedSubject resolve();
}
