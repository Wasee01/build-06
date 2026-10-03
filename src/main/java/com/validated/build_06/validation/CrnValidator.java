package com.validated.build_06.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CrnValidator implements ConstraintValidator<ValidCrn, String> {
    private static final java.util.regex.Pattern CRN_PATTERN = java.util.regex.Pattern.compile("^\\d{5}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) return true; // let @NotBlank handle null/blank
        return CRN_PATTERN.matcher(value).matches();
    }
}