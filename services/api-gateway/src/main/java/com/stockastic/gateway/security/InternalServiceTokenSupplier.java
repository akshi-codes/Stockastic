package com.stockastic.gateway.security;

import reactor.core.publisher.Mono;

@FunctionalInterface
public interface InternalServiceTokenSupplier {
    Mono<String> token();
}
