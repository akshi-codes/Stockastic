package com.stockastic.identity.exception;

public class LoginRateLimitedException extends RuntimeException {
    public LoginRateLimitedException() { super("Too many sign-in attempts. Try again later."); }
}
