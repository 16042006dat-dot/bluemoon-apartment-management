package com.bluemoon.backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;
import java.util.regex.Pattern;

public class ApartmentCodeValidator implements ConstraintValidator<ApartmentCode, String> {

    private static final Pattern PATTERN = Pattern.compile("^[A-Z]{1,2}\\d{3,4}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return PATTERN.matcher(value.trim().toUpperCase(Locale.ROOT)).matches();
    }
}
