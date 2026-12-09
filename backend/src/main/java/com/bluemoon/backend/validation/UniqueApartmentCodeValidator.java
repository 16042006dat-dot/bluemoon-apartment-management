package com.bluemoon.backend.validation;

import com.bluemoon.backend.repository.ApartmentRepository;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

/** Spring tự tiêm ApartmentRepository vào validator này để kiểm tra trùng mã trong Database. */
@RequiredArgsConstructor
public class UniqueApartmentCodeValidator implements ConstraintValidator<UniqueApartmentCode, String> {

    private final ApartmentRepository apartmentRepository;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        String code = value.trim().toUpperCase(Locale.ROOT);
        if (!apartmentRepository.existsByApartmentCode(code)) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate("Mã căn hộ đã tồn tại: " + code).addConstraintViolation();
        return false;
    }
}
