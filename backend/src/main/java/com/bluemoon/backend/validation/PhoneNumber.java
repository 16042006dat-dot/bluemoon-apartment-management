package com.bluemoon.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Số điện thoại Việt Nam: bắt đầu bằng 0 hoặc +84, tổng 10-11 chữ số (cho phép dấu cách, chấm, gạch).
 * Giá trị null / rỗng được coi là hợp lệ (dùng kèm @NotBlank nếu bắt buộc nhập).
 */
@Documented
@Constraint(validatedBy = PhoneNumberValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneNumber {

    String message() default "Số điện thoại không hợp lệ (vd 0912345678 hoặc +84912345678)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
