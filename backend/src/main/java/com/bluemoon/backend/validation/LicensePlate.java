package com.bluemoon.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Biển số xe Việt Nam, vd: 29A-123.45 (ô tô), 29B1-123.45 (xe máy), 30E12345.
 * Giá trị null / rỗng được coi là hợp lệ (dùng kèm @NotBlank nếu bắt buộc nhập).
 */
@Documented
@Constraint(validatedBy = LicensePlateValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface LicensePlate {

    String message() default "Biển số xe không hợp lệ (vd 29A-123.45, 29B1-123.45, 30E12345)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
