package com.bluemoon.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Mã căn hộ đúng định dạng: 1-2 chữ cái + 3-4 chữ số (vd A1203 = tầng 12, căn 03).
 * Giá trị null / rỗng được coi là hợp lệ (dùng kèm @NotBlank nếu bắt buộc nhập).
 */
@Documented
@Constraint(validatedBy = ApartmentCodeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ApartmentCode {

    String message() default "Mã căn hộ phải gồm 1-2 chữ cái và 3-4 chữ số, vd A1203";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
