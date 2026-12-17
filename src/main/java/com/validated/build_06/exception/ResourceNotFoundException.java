
package com.validated.build_06.exception;

public class ResourceNotFoundException extends RuntimeException {

    private final String rule;

    public ResourceNotFoundException(String message) {
        this("resource.not-found", message);
    }

    public ResourceNotFoundException(String rule, String message) {
        super(message);
        this.rule = rule;
    }

    public String getRule() {
        return rule;
    }
}
