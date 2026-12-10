package com.bluemoon.backend.validation;

import com.bluemoon.backend.dto.auth.RegisterRequest;
import com.bluemoon.backend.dto.apartment.ApartmentUpdateRequest;
import com.bluemoon.backend.dto.vehicle.VehicleCreateRequest;
import com.bluemoon.backend.enums.VehicleType;
import com.bluemoon.backend.repository.ApartmentRepository;
import com.bluemoon.backend.repository.UserRepository;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorFactory;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CustomValidatorsTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        // @UniqueEmail cần Repository: giả lập Database chỉ có email taken@gmail.com
        UserRepository userRepository = mock(UserRepository.class);
        when(userRepository.existsByEmail("taken@gmail.com")).thenReturn(true);
        ConstraintValidatorFactory defaults = Validation.byDefaultProvider().configure().getDefaultConstraintValidatorFactory();
        factory = Validation.byDefaultProvider().configure().constraintValidatorFactory(new ConstraintValidatorFactory() {
            @Override
            public <T extends ConstraintValidator<?, ?>> T getInstance(Class<T> type) {
                return type == UniqueEmailValidator.class
                        ? type.cast(new UniqueEmailValidator(userRepository)) : defaults.getInstance(type);
            }

            @Override
            public void releaseInstance(ConstraintValidator<?, ?> instance) {
                defaults.releaseInstance(instance);
            }
        }).buildValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static Set<String> invalidFields(Object target) {
        return validator.validate(target).stream()
                .map(ConstraintViolation::getPropertyPath)
                .map(Object::toString)
                .collect(Collectors.toSet());
    }

    @Test
    void phoneNumber() {
        PhoneNumberValidator v = new PhoneNumberValidator();
        assertTrue(v.isValid("0912345678", null));
        assertTrue(v.isValid("+84 912.345.678", null));
        assertTrue(v.isValid(null, null));
        assertFalse(v.isValid("12345", null));
        assertFalse(v.isValid("0012345678", null));
    }

    @Test
    void licensePlate() {
        LicensePlateValidator v = new LicensePlateValidator();
        assertTrue(v.isValid("29A-123.45", null));
        assertTrue(v.isValid("29b1-123.45", null));
        assertTrue(v.isValid("30E 12345", null));
        assertFalse(v.isValid("ABC-123", null));
        assertFalse(v.isValid("29A-12", null));
    }

    @Test
    void apartmentCode() {
        ApartmentCodeValidator v = new ApartmentCodeValidator();
        assertTrue(v.isValid("A1203", null));
        assertTrue(v.isValid(" a0101 ", null));
        assertFalse(v.isValid("1203", null));
        assertFalse(v.isValid("A12-03", null));
    }

    @Test
    void strongPassword() {
        StrongPasswordValidator v = new StrongPasswordValidator();
        assertTrue(v.isValid("bluemoon2026", null));
        assertFalse(v.isValid("a1".repeat(37), null)); // quá 72 byte của BCrypt
        assertFalse(v.isValid("short1", null));
        assertFalse(v.isValid("onlyletters", null));
        assertFalse(v.isValid("12345678", null));
        assertFalse(v.isValid(null, null));
    }

    @Test
    void uniqueApartmentCode_checksDatabase() {
        ApartmentRepository repo = mock(ApartmentRepository.class);
        when(repo.existsByApartmentCode("A0101")).thenReturn(true);
        UniqueApartmentCodeValidator v = new UniqueApartmentCodeValidator(repo);

        ConstraintValidatorContext context = mock(ConstraintValidatorContext.class, RETURNS_DEEP_STUBS);

        assertTrue(v.isValid("A9999", context));
        assertTrue(v.isValid(null, context));
        assertFalse(v.isValid(" a0101 ", context)); // chuẩn hóa thành A0101 -> đã tồn tại
    }

    @Test
    void registerRequest_reportsEveryInvalidField() {
        RegisterRequest bad = new RegisterRequest("a b", "123", null, "not-an-email", "12", "XYZ");
        assertEquals(Set.of("username", "password", "email", "otp", "apartmentCode"), invalidFields(bad));

        RegisterRequest ok = new RegisterRequest("cudan.a0101", "bluemoon2026", "Nguyễn Văn A",
                "a@gmail.com", "123456", "A0101");
        assertTrue(invalidFields(ok).isEmpty());

        assertEquals(Set.of("email"), invalidFields(new RegisterRequest("cudan.a0101", "bluemoon2026", "Nguyễn Văn A",
                "Taken@gmail.com", "123456", "A0101")));
    }

    @Test
    void vehicleRequest_validatesPlateAndRequiredFields() {
        assertEquals(Set.of("apartmentId", "licensePlate", "vehicleType"),
                invalidFields(new VehicleCreateRequest(null, "XX", null, null, true)));
        assertTrue(invalidFields(new VehicleCreateRequest(1L, "29A-123.45", VehicleType.CAR, "Toyota", true)).isEmpty());
    }

    @Test
    void apartmentUpdateRequest_validatesFormat() {
        assertEquals(Set.of("floor", "area", "phoneNumber"),
                invalidFields(new ApartmentUpdateRequest("A0101", 0, BigDecimal.ZERO, "abc")));
    }
}
