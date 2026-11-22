package com.babala.backend.exception;
public class InvalidRecoveryCodeException extends BusinessRuleException {
 public InvalidRecoveryCodeException(){super("Recovery code is invalid or expired");}
}
