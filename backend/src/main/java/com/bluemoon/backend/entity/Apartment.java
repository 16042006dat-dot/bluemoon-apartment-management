package com.bluemoon.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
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
    @Column(name = "apartment_code", nullable = false, unique = true, length = 20)
    private String apartmentCode;

    @Column(nullable = false)
    private Integer floor;

    /** Diện tích (m2). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal area;

    @Column(name = "owner_name", length = 100)
    private String ownerName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Column(name = "number_of_members", nullable = false)
    private Integer numberOfMembers = 0;

    /** Tình trạng cư trú: EMPTY / OCCUPIED. */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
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
