package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import com.bluemoon.backend.validation.ApartmentCode;
import com.bluemoon.backend.validation.OnCreate;
import com.bluemoon.backend.validation.PhoneNumber;
import com.bluemoon.backend.validation.UniqueApartmentCode;
import jakarta.validation.constraints.*;
import com.bluemoon.backend.enums.ApartmentStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Căn hộ trong chung cư BlueMoon.
 */
@Entity
@Table(name = "apartments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Apartment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Mã căn hộ, VD: A1201 (tầng 12, căn 01). */
    @NotBlank(message = "Mã căn hộ không được để trống")
    @ApartmentCode
    @UniqueApartmentCode(groups = OnCreate.class)
    @Column(name = "apartment_code", nullable = false, unique = true, length = 20)
    private String apartmentCode;

    @NotNull(message = "Tầng không được để trống")
    @Min(value = 1, message = "Tầng phải >= 1")
    @Max(value = 100, message = "Tầng phải <= 100")
    @Column(nullable = false)
    private Integer floor;

    /** Diện tích (m2). */
    @NotNull(message = "Diện tích không được để trống")
    @DecimalMin(value = "0", inclusive = false, message = "Diện tích phải lớn hơn 0")
    @DecimalMax(value = "1000", message = "Diện tích tối đa 1000 m²")
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal area;

    @Size(max = 100, message = "Tên chủ hộ tối đa 100 ký tự")
    @Column(name = "owner_name", length = 100)
    private String ownerName;

    @PhoneNumber
    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Min(value = 0, message = "Số nhân khẩu không được âm")
    @Column(name = "number_of_members", nullable = false)
    private Integer numberOfMembers = 0;

    /** Tình trạng cư trú: EMPTY / OCCUPIED. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApartmentStatus status = ApartmentStatus.EMPTY;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
