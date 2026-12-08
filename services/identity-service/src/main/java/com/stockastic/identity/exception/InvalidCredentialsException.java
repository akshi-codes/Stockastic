package com.stockastic.identity.exception;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() { super("The credentials are invalid or this account cannot sign in."); }
}
