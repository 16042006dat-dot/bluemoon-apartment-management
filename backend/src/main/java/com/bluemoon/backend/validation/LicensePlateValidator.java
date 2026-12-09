package com.bluemoon.backend.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Locale;
import java.util.regex.Pattern;

public class LicensePlateValidator implements ConstraintValidator<LicensePlate, String> {

    private static final Pattern PATTERN = Pattern.compile("^\\d{2}[A-Z]{1,2}\\d?-?(\\d{4,5}|\\d{3}\\.\\d{2})$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        return PATTERN.matcher(value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT)).matches();
    }
}
