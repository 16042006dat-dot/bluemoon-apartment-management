package com.bluemoon.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Mã căn hộ chưa có trong hệ thống (kiểm tra trùng trong Database).
 * Giá trị null / rỗng được coi là hợp lệ (dùng kèm @NotBlank nếu bắt buộc nhập).
 */
@Documented
@Constraint(validatedBy = UniqueApartmentCodeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface UniqueApartmentCode {

    String message() default "Mã căn hộ đã tồn tại";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
