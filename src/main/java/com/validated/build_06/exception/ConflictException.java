package com.validated.build_06.exception;

public class ConflictException extends RuntimeException {
    private final String rule;

    public ConflictException(String rule, String message) {
        super(message);
        this.rule = rule;
    }

    public String getRule() {
        return rule;
    }
}