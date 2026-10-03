package com.validated.build_06.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = CrnValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidCrn {
    String message() default "CRN must be exactly 5 digits";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}