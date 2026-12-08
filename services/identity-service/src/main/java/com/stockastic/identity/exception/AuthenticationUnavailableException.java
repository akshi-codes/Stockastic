package com.stockastic.identity.exception;

public class AuthenticationUnavailableException extends RuntimeException {
    public AuthenticationUnavailableException() { super("Sign-in is temporarily unavailable. Try again later."); }
}
