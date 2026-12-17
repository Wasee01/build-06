
package com.validated.build_06.exception;

public class BadRequestException extends RuntimeException {

    private final String rule;

    public BadRequestException(String rule, String message) {
        super(message);
        this.rule = rule;
    }

    public String getRule() {
        return rule;
    }
}
