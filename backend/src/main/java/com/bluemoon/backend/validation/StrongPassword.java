package com.bluemoon.backend.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Mật khẩu đủ mạnh: tối thiểu 8 ký tự, có ít nhất 1 chữ cái và 1 chữ số.
 * Để trống cũng bị báo lỗi.
 */
@Documented
@Constraint(validatedBy = StrongPasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface StrongPassword {

    String message() default "Mật khẩu phải có ít nhất 8 ký tự, gồm cả chữ và số";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
