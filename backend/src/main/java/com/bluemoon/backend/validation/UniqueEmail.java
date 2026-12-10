package com.bluemoon.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Email chưa có tài khoản nào dùng (kiểm tra trùng trong Database).
 * Giá trị null / rỗng được coi là hợp lệ (dùng kèm @NotBlank nếu bắt buộc nhập).
 */
@Documented
@Constraint(validatedBy = UniqueEmailValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface UniqueEmail {

    String message() default "Email đã được dùng cho một tài khoản khác";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
